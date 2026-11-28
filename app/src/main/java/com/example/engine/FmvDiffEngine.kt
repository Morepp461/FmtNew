package com.example.engine

import com.example.domain.model.ChunkDiffItem
import com.example.domain.model.FmvDocument
import com.example.domain.model.SaveComparisonResult

object FmvDiffEngine {

    fun compare(primary: FmvDocument, secondary: FmvDocument): SaveComparisonResult {
        val identical = primary.metadata.sha256 == secondary.metadata.sha256

        val headerDiffOffsets = mutableListOf<Int>()
        val minHeader = minOf(primary.headerBytes.size, secondary.headerBytes.size)
        for (i in 0 until minHeader) {
            if (primary.headerBytes[i] != secondary.headerBytes[i]) {
                headerDiffOffsets.add(i)
            }
        }

        val maxChunks = maxOf(primary.chunks.size, secondary.chunks.size)
        val chunkDiffs = mutableListOf<ChunkDiffItem>()
        var totalChangedBytes = 0L

        for (idx in 0 until maxChunks) {
            val c1 = primary.chunks.getOrNull(idx)
            val c2 = secondary.chunks.getOrNull(idx)

            if (c1 == null && c2 != null) {
                chunkDiffs.add(
                    ChunkDiffItem(
                        chunkIndex = idx,
                        status = "Added in comparison file",
                        sizeDelta = c2.decompressedBytes.size,
                        changedByteCount = c2.decompressedBytes.size,
                        firstDiffOffset = 0,
                        beforeHexPreview = "(none)",
                        afterHexPreview = BinaryUtils.toHexString(c2.decompressedBytes, 0, 24),
                        nearbyStrings = emptyList()
                    )
                )
                totalChangedBytes += c2.decompressedBytes.size
                continue
            }
            if (c1 != null && c2 == null) {
                chunkDiffs.add(
                    ChunkDiffItem(
                        chunkIndex = idx,
                        status = "Removed in comparison file",
                        sizeDelta = -c1.decompressedBytes.size,
                        changedByteCount = c1.decompressedBytes.size,
                        firstDiffOffset = 0,
                        beforeHexPreview = BinaryUtils.toHexString(c1.decompressedBytes, 0, 24),
                        afterHexPreview = "(none)",
                        nearbyStrings = emptyList()
                    )
                )
                totalChangedBytes += c1.decompressedBytes.size
                continue
            }

            if (c1 != null && c2 != null) {
                val b1 = if (c1.decompressedBytes.isNotEmpty()) c1.decompressedBytes else c1.compressedBytes
                val b2 = if (c2.decompressedBytes.isNotEmpty()) c2.decompressedBytes else c2.compressedBytes
                val minLen = minOf(b1.size, b2.size)
                var changed = kotlin.math.abs(b1.size - b2.size)
                var firstDiff: Int? = null
                for (i in 0 until minLen) {
                    if (b1[i] != b2[i]) {
                        if (firstDiff == null) firstDiff = i
                        changed++
                    }
                }
                if (firstDiff == null && b1.size != b2.size) {
                    firstDiff = minLen
                }
                if (changed > 0) {
                    totalChangedBytes += changed
                    val previewOffset = maxOf(0, (firstDiff ?: 0) - 4)
                    val nearby = extractNearbyStrings(b2, previewOffset)
                    chunkDiffs.add(
                        ChunkDiffItem(
                            chunkIndex = idx,
                            status = "Modified",
                            sizeDelta = b2.size - b1.size,
                            changedByteCount = changed,
                            firstDiffOffset = firstDiff,
                            beforeHexPreview = BinaryUtils.toHexString(b1, previewOffset, 24),
                            afterHexPreview = BinaryUtils.toHexString(b2, previewOffset, 24),
                            nearbyStrings = nearby
                        )
                    )
                }
            }
        }

        return SaveComparisonResult(
            primaryName = primary.metadata.fileName,
            secondaryName = secondary.metadata.fileName,
            primarySize = primary.metadata.fileSizeBytes,
            secondarySize = secondary.metadata.fileSizeBytes,
            primarySha256 = primary.metadata.sha256,
            secondarySha256 = secondary.metadata.sha256,
            identicalFiles = identical,
            headerDiffOffsets = headerDiffOffsets.take(64),
            chunkDiffs = chunkDiffs,
            totalChangedBytes = totalChangedBytes
        )
    }

    private fun extractNearbyStrings(bytes: ByteArray, aroundOffset: Int): List<String> {
        val start = maxOf(0, aroundOffset - 64)
        val end = minOf(bytes.size, aroundOffset + 128)
        val results = mutableListOf<String>()
        var s = -1
        for (i in start until end) {
            val c = bytes[i].toInt() and 0xFF
            if (c in 32..126) {
                if (s < 0) s = i
            } else {
                if (s >= 0 && i - s >= 3) {
                    val str = String(bytes, s, i - s, Charsets.UTF_8).trim()
                    if (str.any { it.isLetterOrDigit() }) results.add(str)
                }
                s = -1
            }
        }
        return results.distinct().take(5)
    }
}
