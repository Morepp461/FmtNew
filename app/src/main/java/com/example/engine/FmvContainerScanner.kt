package com.example.engine

import com.example.domain.model.ChunkInfo
import com.example.domain.model.CompressionType
import com.example.domain.model.FmvChunkData
import java.io.ByteArrayOutputStream
import com.github.luben.zstd.Zstd
import com.github.luben.zstd.ZstdInputStream
import java.util.zip.GZIPInputStream
import java.util.zip.Inflater

data class ScannedContainer(
    val headerBytes: ByteArray,
    val chunks: List<ChunkWithGap>,
    val trailingBytes: ByteArray,
    val detectedSignature: String,
    val formatVersionHint: String,
    val primaryCompression: CompressionType,
    val warnings: List<String>
)

data class ChunkWithGap(
    val precedingGapBytes: ByteArray,
    val chunkData: FmvChunkData
)

object FmvContainerScanner {

    private val FMV1_MAGIC = byteArrayOf(0x46, 0x4D, 0x56, 0x31) // "FMV1"
    private val ZSTD_MAGIC = byteArrayOf(0x28, 0xB5.toByte(), 0x2F, 0xFD.toByte())

    fun scan(rawBytes: ByteArray): ScannedContainer {
        if (rawBytes.isEmpty()) {
            return ScannedContainer(
                headerBytes = ByteArray(0),
                chunks = emptyList(),
                trailingBytes = ByteArray(0),
                detectedSignature = "EMPTY",
                formatVersionHint = "Empty File",
                primaryCompression = CompressionType.UNKNOWN,
                warnings = listOf("File contains 0 bytes.")
            )
        }

        val warnings = mutableListOf<String>()

        // 1. Check structured FMV1 container (used by verifiable FM21 binary test/schema containers)
        if (rawBytes.size >= 16 && rawBytes.copyOfRange(0, 4).contentEquals(FMV1_MAGIC)) {
            val parsedFmv1 = tryScanFmv1Container(rawBytes)
            if (parsedFmv1 != null) return parsedFmv1
        }

        // 2. Check GZIP wrapper
        if (rawBytes.size >= 10 && rawBytes[0] == 0x1F.toByte() && rawBytes[1] == 0x8B.toByte()) {
            val gunzipped = tryGunzip(rawBytes)
            if (gunzipped != null) {
                val info = ChunkInfo(
                    index = 0,
                    compressedOffset = 0,
                    compressedLength = rawBytes.size,
                    uncompressedLength = gunzipped.size,
                    compressionType = CompressionType.GZIP,
                    zlibHeaderHex = "1F 8B",
                    compressionLevel = 6,
                    computedAdler32 = BinaryUtils.computeAdler32(gunzipped),
                    trailerAdler32 = 0L,
                    adlerValid = true
                )
                return ScannedContainer(
                    headerBytes = rawBytes.copyOfRange(0, minOf(64, rawBytes.size)),
                    chunks = listOf(
                        ChunkWithGap(
                            precedingGapBytes = ByteArray(0),
                            chunkData = FmvChunkData(info, rawBytes.copyOf(), gunzipped)
                        )
                    ),
                    trailingBytes = ByteArray(0),
                    detectedSignature = "GZIP Stream (1F 8B)",
                    formatVersionHint = "GZIP Wrapped Save Container",
                    primaryCompression = CompressionType.GZIP,
                    warnings = warnings
                )
            }
        }

        // 3. Scan for RFC 1950 Zlib streams (0x78 0x01, 0x78 0x5E, 0x78 0x9C, 0x78 0xDA, etc.)
        val zlibChunks = mutableListOf<ChunkWithGap>()
        var cursor = 0
        var headerBytes = ByteArray(0)
        var firstChunkFound = false

        var pos = 0
        while (pos < rawBytes.size - 6) {
            if (isCandidateZlibHeader(rawBytes, pos)) {
                val inflated = tryInflateZlib(rawBytes, pos)
                if (inflated != null && inflated.bytesRead >= 8 && inflated.output.isNotEmpty()) {
                    val gap = rawBytes.copyOfRange(cursor, pos)
                    if (!firstChunkFound) {
                        headerBytes = gap
                        firstChunkFound = true
                    }
                    val actualGap = if (zlibChunks.isEmpty()) ByteArray(0) else gap
                    val cmf = rawBytes[pos].toInt() and 0xFF
                    val flg = rawBytes[pos + 1].toInt() and 0xFF
                    val flevel = (flg shr 6) and 0x03
                    val compressionLevel = when (flevel) {
                        0 -> 1
                        1 -> 5
                        2 -> 6
                        else -> 9
                    }
                    val compSlice = rawBytes.copyOfRange(pos, pos + inflated.bytesRead)
                    val trailerAdler = if (inflated.bytesRead >= 4) {
                        BinaryUtils.readUInt32BE(rawBytes, pos + inflated.bytesRead - 4)
                    } else 0L
                    val computedAdler = BinaryUtils.computeAdler32(inflated.output)
                    val info = ChunkInfo(
                        index = zlibChunks.size,
                        compressedOffset = pos,
                        compressedLength = inflated.bytesRead,
                        uncompressedLength = inflated.output.size,
                        compressionType = CompressionType.ZLIB,
                        zlibHeaderHex = "%02X %02X".format(cmf, flg),
                        compressionLevel = compressionLevel,
                        computedAdler32 = computedAdler,
                        trailerAdler32 = trailerAdler,
                        adlerValid = trailerAdler == computedAdler
                    )
                    zlibChunks.add(
                        ChunkWithGap(
                            precedingGapBytes = actualGap,
                            chunkData = FmvChunkData(info, compSlice, inflated.output)
                        )
                    )
                    pos += inflated.bytesRead
                    cursor = pos
                    continue
                }
            }
            pos++
        }

        if (zlibChunks.isNotEmpty()) {
            val trailing = rawBytes.copyOfRange(cursor, rawBytes.size)
            val sig = detectHeaderSignature(headerBytes)
            return ScannedContainer(
                headerBytes = headerBytes,
                chunks = zlibChunks,
                trailingBytes = trailing,
                detectedSignature = sig,
                formatVersionHint = "Sports Interactive Zlib Compound Container (${zlibChunks.size} streams)",
                primaryCompression = CompressionType.ZLIB,
                warnings = warnings
            )
        }

        // 4. Scan and decompress concatenated Zstandard frames.
        val zstdOffsets = findZstdFrames(rawBytes)
        if (zstdOffsets.isNotEmpty()) {
            val zstdHeader = rawBytes.copyOfRange(0, zstdOffsets.first())
            val zstdChunks = mutableListOf<ChunkWithGap>()
            var frameCursor = zstdOffsets.first()
            var frameIndex = 0
            for (offset in zstdOffsets) {
                if (offset < frameCursor) continue
                if (offset > frameCursor) {
                    val gap = rawBytes.copyOfRange(frameCursor, offset)
                    if (gap.any { it != 0.toByte() }) warnings.add("Unclassified ${gap.size}-byte gap before Zstandard frame $frameIndex was preserved.")
                    frameCursor = offset
                }
                val frameSize = try { Zstd.findFrameCompressedSize(rawBytes, offset).toInt() } catch (_: Exception) { -1 }
                if (frameSize <= 0 || offset.toLong() + frameSize > rawBytes.size.toLong()) {
                    warnings.add("Zstandard frame at byte $offset could not be bounded safely; remaining bytes were preserved.")
                    break
                }
                val endOffset = offset + frameSize
                val compressed = rawBytes.copyOfRange(offset, endOffset)
                val decompressed = try { ZstdInputStream(compressed.inputStream()).use { it.readBytes() } } catch (e: Exception) {
                    warnings.add("Zstandard frame $frameIndex failed decompression: ${e.message ?: "unknown error"}.")
                    ByteArray(0)
                }
                zstdChunks.add(ChunkWithGap(
                    precedingGapBytes = if (frameIndex == 0) ByteArray(0) else rawBytes.copyOfRange(frameCursor, offset),
                    chunkData = FmvChunkData(
                        info = ChunkInfo(index = frameIndex, compressedOffset = offset, compressedLength = frameSize,
                            uncompressedLength = decompressed.size, compressionType = CompressionType.ZSTD,
                            zlibHeaderHex = "28 B5 2F FD", compressionLevel = 0, computedAdler32 = 0L,
                            trailerAdler32 = 0L, adlerValid = decompressed.isNotEmpty()),
                        compressedBytes = compressed, decompressedBytes = decompressed
                    )
                ))
                frameCursor = endOffset
                frameIndex++
            }
            // The final archive frame is a member manifest. Its offsets are relative
            // to byte 26 and include each frame's 4-byte compressed-size prefix.
            val manifestEntry = zstdChunks.lastOrNull { chunk ->
                val data = chunk.chunkData.decompressedBytes
                data.size >= 8 && readUInt32LE(data, 0).toInt() in 1..256
            }?.chunkData?.decompressedBytes
            val memberRanges = manifestEntry?.let { parseFmfMemberManifest(it) }.orEmpty()
            val namedChunks = zstdChunks.map { item ->
                val memberOffset = item.chunkData.info.compressedOffset - 30
                val name = memberRanges.firstOrNull { memberOffset.toLong() in it.start until it.end }?.name
                item.copy(chunkData = item.chunkData.copy(info = item.chunkData.info.copy(memberName = name)))
            }
            val trailing = rawBytes.copyOfRange(frameCursor, rawBytes.size)
            if (zstdChunks.isEmpty() || zstdChunks.any { it.chunkData.decompressedBytes.isEmpty() }) {
                warnings.add("One or more Zstandard frames could not be decompressed; original compressed bytes remain preserved.")
            }
            return ScannedContainer(headerBytes = zstdHeader, chunks = namedChunks, trailingBytes = trailing,
                detectedSignature = detectHeaderSignature(zstdHeader),
                formatVersionHint = "Sports Interactive Zstd Container (${zstdChunks.size} frames)",
                primaryCompression = CompressionType.ZSTD, warnings = warnings)
        }

        // 5. Check for corrupted standalone RFC 1950 Zlib stream starting at offset 0
        if (rawBytes.size >= 6 && isCandidateZlibHeader(rawBytes, 0)) {
            val cmf = rawBytes[0].toInt() and 0xFF
            val flg = rawBytes[1].toInt() and 0xFF
            val headerHex = "%02X %02X".format(cmf, flg)
            warnings.add(
                "File starts with RFC 1950 Zlib header ($headerHex), but stream decompression failed (corrupted or truncated)."
            )
            val failedChunk = ChunkWithGap(
                precedingGapBytes = ByteArray(0),
                chunkData = FmvChunkData(
                    info = ChunkInfo(
                        index = 0,
                        compressedOffset = 0,
                        compressedLength = rawBytes.size,
                        uncompressedLength = 0,
                        compressionType = CompressionType.ZLIB,
                        zlibHeaderHex = headerHex,
                        compressionLevel = (flg shr 6) and 0x03,
                        computedAdler32 = 0L,
                        trailerAdler32 = if (rawBytes.size >= 6) BinaryUtils.readUInt32BE(rawBytes, rawBytes.size - 4) else 0L,
                        adlerValid = false
                    ),
                    compressedBytes = rawBytes.copyOf(),
                    decompressedBytes = ByteArray(0)
                )
            )
            return ScannedContainer(
                headerBytes = ByteArray(0),
                chunks = listOf(failedChunk),
                trailingBytes = ByteArray(0),
                detectedSignature = "Corrupted Zlib [$headerHex]",
                formatVersionHint = "Corrupted Zlib Stream",
                primaryCompression = CompressionType.ZLIB,
                warnings = warnings
            )
        }

        // 6. Fallback: Raw Uncompressed Binary Container
        val rawHeader = rawBytes.copyOfRange(0, minOf(64, rawBytes.size))
        val rawChunk = ChunkWithGap(
            precedingGapBytes = ByteArray(0),
            chunkData = FmvChunkData(
                info = ChunkInfo(
                    index = 0,
                    compressedOffset = 0,
                    compressedLength = rawBytes.size,
                    uncompressedLength = rawBytes.size,
                    compressionType = CompressionType.UNCOMPRESSED,
                    zlibHeaderHex = "RAW",
                    compressionLevel = 0,
                    computedAdler32 = BinaryUtils.computeAdler32(rawBytes),
                    trailerAdler32 = BinaryUtils.computeAdler32(rawBytes),
                    adlerValid = true
                ),
                compressedBytes = rawBytes.copyOf(),
                decompressedBytes = rawBytes.copyOf()
            )
        )
        warnings.add("No standard Zlib/Zstd/GZIP streams detected; treating payload as raw uncompressed binary.")
        return ScannedContainer(
            headerBytes = rawHeader,
            chunks = listOf(rawChunk),
            trailingBytes = ByteArray(0),
            detectedSignature = detectHeaderSignature(rawHeader),
            formatVersionHint = "Uncompressed Binary Container",
            primaryCompression = CompressionType.UNCOMPRESSED,
            warnings = warnings
        )
    }

    private fun tryScanFmv1Container(rawBytes: ByteArray): ScannedContainer? {
        if (rawBytes.size < 16) return null
        val version = BinaryUtils.readInt32LE(rawBytes, 4)
        val chunkCount = BinaryUtils.readInt32LE(rawBytes, 8)
        val headerSize = BinaryUtils.readInt32LE(rawBytes, 12)
        if (chunkCount <= 0 || chunkCount > 4096 || headerSize < 16 || headerSize > rawBytes.size) {
            return null
        }
        val expectedDirEnd = 16 + chunkCount * 12
        if (expectedDirEnd > headerSize) return null

        val chunks = mutableListOf<ChunkWithGap>()
        var offset = headerSize
        for (i in 0 until chunkCount) {
            val entryOffset = 16 + i * 12
            val compLen = BinaryUtils.readInt32LE(rawBytes, entryOffset)
            val expectedUncompLen = BinaryUtils.readInt32LE(rawBytes, entryOffset + 4)
            val expectedAdler = BinaryUtils.readInt32LE(rawBytes, entryOffset + 8).toLong() and 0xFFFFFFFFL
            if (compLen <= 0 || offset + compLen > rawBytes.size) return null

            val compSlice = rawBytes.copyOfRange(offset, offset + compLen)
            val inflated = tryInflateZlib(compSlice, 0)
            val cmf = compSlice[0].toInt() and 0xFF
            val flg = compSlice[1].toInt() and 0xFF
            val flevel = (flg shr 6) and 0x03
            val compLevel = when (flevel) {
                0 -> 1
                1 -> 5
                2 -> 6
                else -> 9
            }

            if (inflated == null) {
                chunks.add(
                    ChunkWithGap(
                        precedingGapBytes = ByteArray(0),
                        chunkData = FmvChunkData(
                            info = ChunkInfo(
                                index = i,
                                compressedOffset = offset,
                                compressedLength = compLen,
                                uncompressedLength = expectedUncompLen,
                                compressionType = CompressionType.ZLIB,
                                zlibHeaderHex = "%02X %02X".format(cmf, flg),
                                compressionLevel = compLevel,
                                computedAdler32 = 0L,
                                trailerAdler32 = expectedAdler,
                                adlerValid = false
                            ),
                            compressedBytes = compSlice,
                            decompressedBytes = ByteArray(0)
                        )
                    )
                )
            } else {
                val computedAdler = BinaryUtils.computeAdler32(inflated.output)
                chunks.add(
                    ChunkWithGap(
                        precedingGapBytes = ByteArray(0),
                        chunkData = FmvChunkData(
                            info = ChunkInfo(
                                index = i,
                                compressedOffset = offset,
                                compressedLength = compLen,
                                uncompressedLength = inflated.output.size,
                                compressionType = CompressionType.ZLIB,
                                zlibHeaderHex = "%02X %02X".format(cmf, flg),
                                compressionLevel = compLevel,
                                computedAdler32 = computedAdler,
                                trailerAdler32 = expectedAdler,
                                adlerValid = computedAdler == expectedAdler && inflated.output.size == expectedUncompLen
                            ),
                            compressedBytes = compSlice,
                            decompressedBytes = inflated.output
                        )
                    )
                )
            }
            offset += compLen
        }

        val trailing = rawBytes.copyOfRange(offset, rawBytes.size)
        val warnings = mutableListOf<String>()
        if (chunks.any { !it.chunkData.info.adlerValid }) {
            warnings.add("One or more FMV1 chunks failed Adler-32 or length verification.")
        }
        return ScannedContainer(
            headerBytes = rawBytes.copyOfRange(0, headerSize),
            chunks = chunks,
            trailingBytes = trailing,
            detectedSignature = "FMV1 (v$version)",
            formatVersionHint = "FM21 Touch Structured Container (FMV1 v$version)",
            primaryCompression = CompressionType.ZLIB,
            warnings = warnings
        )
    }

    private fun isCandidateZlibHeader(bytes: ByteArray, offset: Int): Boolean {
        val cmf = bytes[offset].toInt() and 0xFF
        val flg = bytes[offset + 1].toInt() and 0xFF
        val cm = cmf and 0x0F
        val cinfo = (cmf shr 4) and 0x0F
        val fdict = (flg shr 5) and 0x01
        if (cm != 8 || cinfo > 7 || fdict != 0) return false
        return ((cmf shl 8) + flg) % 31 == 0
    }

    private data class InflateResult(val output: ByteArray, val bytesRead: Int)

    private fun tryInflateZlib(bytes: ByteArray, offset: Int): InflateResult? {
        val inflater = Inflater()
        return try {
            inflater.setInput(bytes, offset, bytes.size - offset)
            val baos = ByteArrayOutputStream(8192)
            val buffer = ByteArray(4096)
            var guardIterations = 0
            while (!inflater.finished() && guardIterations < 65536) {
                val count = inflater.inflate(buffer)
                if (count == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) return null
                } else {
                    baos.write(buffer, 0, count)
                }
                guardIterations++
            }
            if (!inflater.finished()) return null
            val bytesRead = inflater.bytesRead.toInt()
            if (bytesRead <= 0) return null
            InflateResult(baos.toByteArray(), bytesRead)
        } catch (_: Exception) {
            null
        } finally {
            inflater.end()
        }
    }

    private fun tryGunzip(bytes: ByteArray): ByteArray? {
        return try {
            GZIPInputStream(bytes.inputStream()).use { it.readBytes() }
        } catch (_: Exception) {
            null
        }
    }

    private fun findZstdFrames(bytes: ByteArray): List<Int> {
        val hits = mutableListOf<Int>()
        var i = 0
        while (i <= bytes.size - 4) {
            if (bytes[i] == ZSTD_MAGIC[0] &&
                bytes[i + 1] == ZSTD_MAGIC[1] &&
                bytes[i + 2] == ZSTD_MAGIC[2] &&
                bytes[i + 3] == ZSTD_MAGIC[3]
            ) {
                hits.add(i)
                i += 4
            } else {
                i++
            }
        }
        return hits
    }

    private fun detectHeaderSignature(headerBytes: ByteArray): String {
        if (headerBytes.isEmpty()) return "None (Stream starts at byte 0)"
        val ascii = BinaryUtils.toAsciiPreview(headerBytes, 0, minOf(32, headerBytes.size))
            .replace(".", "")
            .trim()
        val hexPrefix = BinaryUtils.toHexString(headerBytes, 0, minOf(8, headerBytes.size))
        return if (ascii.length >= 3) "$ascii [$hexPrefix]" else "Binary [$hexPrefix]"
    }
    private fun readUInt32LE(bytes: ByteArray, offset: Int): Long {
        if (offset < 0 || offset + 4 > bytes.size) return -1L
        return (bytes[offset].toLong() and 0xFF) or
            ((bytes[offset + 1].toLong() and 0xFF) shl 8) or
            ((bytes[offset + 2].toLong() and 0xFF) shl 16) or
            ((bytes[offset + 3].toLong() and 0xFF) shl 24)
    }

    private data class FmfMemberRange(val start: Long, val end: Long, val name: String)

    private fun parseFmfMemberManifest(data: ByteArray): List<FmfMemberRange> {
        val result = mutableListOf<FmfMemberRange>()
        var cursor = 0
        fun readLength(): Int {
            val value = readUInt32LE(data, cursor)
            if (value < 0 || value > 1_000_000) throw IllegalArgumentException("Invalid FMF manifest string length")
            cursor += 4
            return value.toInt()
        }
        fun readString(): String {
            val length = readLength()
            if (cursor + length > data.size) throw IllegalArgumentException("Truncated FMF manifest string")
            val value = String(data, cursor, length, Charsets.UTF_8)
            cursor += length
            return value
        }
        fun readMember(prefix: String = "") {
            val parts = mutableListOf<String>()
            var partCount = 0
            while (partCount++ < 32) {
                val part = readString()
                parts.add(part)
                if (part.startsWith(".")) break
            }
            val offset = readUInt64LE(data, cursor); cursor += 8
            val storedLength = readUInt64LE(data, cursor); cursor += 8
            val plainLength = readUInt64LE(data, cursor); cursor += 8
            cursor += 16
            if (offset >= 0 && storedLength > 0 && plainLength >= 0 && offset <= Long.MAX_VALUE - storedLength) {
                result.add(FmfMemberRange(offset, offset + storedLength, (prefix + parts.joinToString("")).trimStart('/')))
            }
        }
        return try {
            readString()
            val count = readLength()
            if (count !in 0..100_000) return emptyList()
            repeat(count) { readMember() }
            val subCount = readLength()
            if (subCount !in 0..10_000) return result
            repeat(subCount) {
                val subName = readString()
                val childCount = readLength()
                if (childCount !in 0..100_000) return result
                repeat(childCount) { readMember("$subName/") }
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun readUInt64LE(bytes: ByteArray, offset: Int): Long {
        if (offset < 0 || offset + 8 > bytes.size) return -1L
        var value = 0L
        for (i in 0 until 8) value = value or ((bytes[offset + i].toLong() and 0xFF) shl (8 * i))
        return value
    }

}
