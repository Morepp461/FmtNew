package com.example.engine

import com.example.domain.model.CompressionType
import com.example.domain.model.FieldBinding
import com.example.domain.model.FieldDataType
import com.example.domain.model.FmvDocument
import com.example.domain.model.PatchOperation
import com.example.domain.model.SaveValidationStatus
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater
import java.util.zip.GZIPOutputStream

data class SerializationOutcome(
    val success: Boolean,
    val outputBytes: ByteArray,
    val outputSha256: String,
    val reParsedDocument: FmvDocument?,
    val messages: List<String>
)

object FmvSerializer {

    private val FMV1_MAGIC = byteArrayOf(0x46, 0x4D, 0x56, 0x31)

    fun serializeAndVerify(
        document: FmvDocument,
        chunkGaps: List<ByteArray>,
        patches: List<PatchOperation>,
        targetFileName: String
    ): SerializationOutcome {
        if (document.chunks.isEmpty()) {
            return SerializationOutcome(
                success = false,
                outputBytes = ByteArray(0),
                outputSha256 = "",
                reParsedDocument = null,
                messages = listOf("No binary chunks present in document to serialize.")
            )
        }

        // Group patches by chunk index
        val patchesByChunk = patches.filter { it.binding != null }.groupBy { it.binding!!.chunkIndex }

        // Clone decompressed buffers & apply patches
        val updatedCompressedChunks = mutableListOf<ByteArray>()
        val updatedUncompressedLengths = mutableListOf<Int>()
        val updatedAdlers = mutableListOf<Long>()

        for (i in document.chunks.indices) {
            val chunk = document.chunks[i]
            val chunkPatches = patchesByChunk[i].orEmpty()

            if (chunkPatches.isEmpty()) {
                updatedCompressedChunks.add(chunk.compressedBytes.copyOf())
                updatedUncompressedLengths.add(chunk.decompressedBytes.size)
                updatedAdlers.add(chunk.info.computedAdler32)
                continue
            }

            if (chunk.info.compressionType == CompressionType.ZSTD) {
                return SerializationOutcome(
                    success = false,
                    outputBytes = ByteArray(0),
                    outputSha256 = "",
                    reParsedDocument = null,
                    messages = listOf("Chunk #$i uses Zstd compression, which is read-only without native Zstd codec.")
                )
            }

            val mutableDecompressed = chunk.decompressedBytes.copyOf()
            for (patch in chunkPatches) {
                val binding = patch.binding!!
                if (!applyPatchToBuffer(mutableDecompressed, binding, patch.newValue)) {
                    return SerializationOutcome(
                        success = false,
                        outputBytes = ByteArray(0),
                        outputSha256 = "",
                        reParsedDocument = null,
                        messages = listOf("Failed applying patch '${patch.fieldLabel}' at offset ${binding.offset}.")
                    )
                }
            }

            val adler = BinaryUtils.computeAdler32(mutableDecompressed)
            val recompressed = when (chunk.info.compressionType) {
                CompressionType.ZLIB -> deflateZlib(mutableDecompressed, chunk.info.compressionLevel)
                CompressionType.GZIP -> gzipBytes(mutableDecompressed)
                CompressionType.UNCOMPRESSED -> mutableDecompressed
                else -> return SerializationOutcome(
                    success = false,
                    outputBytes = ByteArray(0),
                    outputSha256 = "",
                    reParsedDocument = null,
                    messages = listOf("Unsupported compression type ${chunk.info.compressionType} on chunk #$i.")
                )
            }
            updatedCompressedChunks.add(recompressed)
            updatedUncompressedLengths.add(mutableDecompressed.size)
            updatedAdlers.add(adler)
        }

        val headerClone = document.headerBytes.copyOf()
        val isFmv1 = headerClone.size >= 16 && headerClone.copyOfRange(0, 4).contentEquals(FMV1_MAGIC)
        if (isFmv1) {
            for (i in updatedCompressedChunks.indices) {
                val entryOffset = 16 + i * 12
                if (entryOffset + 12 <= headerClone.size) {
                    BinaryUtils.writeInt32LE(headerClone, entryOffset, updatedCompressedChunks[i].size)
                    BinaryUtils.writeInt32LE(headerClone, entryOffset + 4, updatedUncompressedLengths[i])
                    BinaryUtils.writeInt32LE(headerClone, entryOffset + 8, updatedAdlers[i].toInt())
                }
            }
        }

        val out = ByteArrayOutputStream(document.rawFileBytes.size + 1024)
        out.write(headerClone)
        for (i in updatedCompressedChunks.indices) {
            val gap = chunkGaps.getOrNull(i)
            if (gap != null && gap.isNotEmpty()) out.write(gap)
            out.write(updatedCompressedChunks[i])
        }
        if (document.trailingBytes.isNotEmpty()) {
            out.write(document.trailingBytes)
        }

        val outputBytes = out.toByteArray()
        val outputSha = BinaryUtils.sha256Hex(outputBytes)

        // Post-Export Validation: Re-parse and verify integrity
        val reParsed = FmvParser.parse(
            fileName = targetFileName,
            sourceUri = null,
            rawBytes = outputBytes
        ).document

        val verificationErrors = mutableListOf<String>()
        if (reParsed.metadata.validationStatus == SaveValidationStatus.CORRUPTED) {
            verificationErrors.add("Re-parsed export failed container integrity / Adler-32 check.")
        }
        if (reParsed.chunks.size != document.chunks.size) {
            verificationErrors.add("Chunk count mismatch after serialization: expected ${document.chunks.size}, got ${reParsed.chunks.size}.")
        }
        for (patch in patches) {
            val binding = patch.binding ?: continue
            val chunk = reParsed.chunks.getOrNull(binding.chunkIndex)
            if (chunk == null || binding.offset + binding.byteLength > chunk.decompressedBytes.size) {
                verificationErrors.add("Patched offset missing after re-parse for ${patch.fieldLabel}.")
            } else {
                val verifiedValue = readBindingValue(chunk.decompressedBytes, binding)
                if (verifiedValue != patch.newValue) {
                    verificationErrors.add("Verification mismatch on ${patch.fieldLabel}: expected '${patch.newValue}', got '$verifiedValue'.")
                }
            }
        }

        return SerializationOutcome(
            success = verificationErrors.isEmpty(),
            outputBytes = outputBytes,
            outputSha256 = outputSha,
            reParsedDocument = reParsed,
            messages = if (verificationErrors.isEmpty()) {
                listOf("Serialized ${outputBytes.size} bytes, re-parsed ${reParsed.chunks.size} chunk(s), Adler-32 & SHA-256 verified.")
            } else {
                verificationErrors
            }
        )
    }

    private fun applyPatchToBuffer(buffer: ByteArray, binding: FieldBinding, newValue: String): Boolean {
        if (binding.offset < 0 || binding.offset + binding.byteLength > buffer.size) return false
        return try {
            when (binding.dataType) {
                FieldDataType.UINT8 -> BinaryUtils.writeUInt8(buffer, binding.offset, newValue.toInt())
                FieldDataType.INT16_LE -> BinaryUtils.writeInt16LE(buffer, binding.offset, newValue.toInt())
                FieldDataType.INT32_LE -> BinaryUtils.writeInt32LE(buffer, binding.offset, newValue.toInt())
                FieldDataType.INT64_LE -> BinaryUtils.writeInt64LE(buffer, binding.offset, newValue.toLong())
                FieldDataType.UTF8_FIXED -> BinaryUtils.writeFixedUtf8(buffer, binding.offset, binding.byteLength, newValue)
                FieldDataType.UTF16_LE_FIXED -> BinaryUtils.writeFixedUtf16LE(buffer, binding.offset, binding.byteLength, newValue)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun readBindingValue(buffer: ByteArray, binding: FieldBinding): String {
        return when (binding.dataType) {
            FieldDataType.UINT8 -> BinaryUtils.readUInt8(buffer, binding.offset).toString()
            FieldDataType.INT16_LE -> BinaryUtils.readInt16LE(buffer, binding.offset).toString()
            FieldDataType.INT32_LE -> BinaryUtils.readInt32LE(buffer, binding.offset).toString()
            FieldDataType.INT64_LE -> BinaryUtils.readInt64LE(buffer, binding.offset).toString()
            FieldDataType.UTF8_FIXED -> BinaryUtils.readFixedUtf8(buffer, binding.offset, binding.byteLength)
            FieldDataType.UTF16_LE_FIXED -> BinaryUtils.readFixedUtf16LE(buffer, binding.offset, binding.byteLength)
        }
    }

    fun deflateZlib(input: ByteArray, level: Int): ByteArray {
        val safeLevel = level.coerceIn(1, 9)
        val deflater = Deflater(safeLevel)
        return try {
            deflater.setInput(input)
            deflater.finish()
            val baos = ByteArrayOutputStream(input.size)
            val buffer = ByteArray(4096)
            while (!deflater.finished()) {
                val count = deflater.deflate(buffer)
                if (count > 0) baos.write(buffer, 0, count)
            }
            baos.toByteArray()
        } finally {
            deflater.end()
        }
    }

    private fun gzipBytes(input: ByteArray): ByteArray {
        val baos = ByteArrayOutputStream(input.size)
        GZIPOutputStream(baos).use { it.write(input) }
        return baos.toByteArray()
    }
}
