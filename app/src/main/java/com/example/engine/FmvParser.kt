package com.example.engine

import com.example.domain.model.CompressionType
import com.example.domain.model.FmvDocument
import com.example.domain.model.SaveMetadata
import com.example.domain.model.SaveValidationStatus

data class ParsedFmvResult(
    val document: FmvDocument,
    val chunkGaps: List<ByteArray>
)

object FmvParser {

    fun parse(
        fileName: String,
        sourceUri: String?,
        rawBytes: ByteArray,
        lastModifiedMillis: Long = System.currentTimeMillis()
    ): ParsedFmvResult {
        val scanned = FmvContainerScanner.scan(rawBytes)
        val chunks = scanned.chunks.map { it.chunkData }
        val chunkGaps = scanned.chunks.map { it.precedingGapBytes }

        val decoded = FmvEntityDecoder.decode(chunks)
        val allWarnings = scanned.warnings + decoded.warnings

        val hasInvalidAdler = chunks.any { !it.info.adlerValid }
        val hasStructuredEntities =
            decoded.players.isNotEmpty() || decoded.clubs.isNotEmpty() ||
                decoded.staff.isNotEmpty() || decoded.competitions.isNotEmpty() ||
                decoded.nations.isNotEmpty()

        val status = when {
            rawBytes.isEmpty() || hasInvalidAdler -> SaveValidationStatus.CORRUPTED
            scanned.primaryCompression == CompressionType.ZSTD -> SaveValidationStatus.UNMAPPED_FORMAT
            !hasStructuredEntities -> SaveValidationStatus.UNMAPPED_FORMAT
            allWarnings.isNotEmpty() -> SaveValidationStatus.VALID_WITH_WARNINGS
            else -> SaveValidationStatus.VALID
        }

        val decompressedTotal = chunks.sumOf { it.decompressedBytes.size.toLong() }
        val magicHex = BinaryUtils.toHexString(rawBytes, 0, minOf(8, rawBytes.size))
        val headerHexPreview = BinaryUtils.toHexString(scanned.headerBytes, 0, minOf(32, scanned.headerBytes.size))
        val headerAsciiPreview = BinaryUtils.toAsciiPreview(scanned.headerBytes, 0, minOf(32, scanned.headerBytes.size))

        val metadata = SaveMetadata(
            fileName = fileName,
            sourceUri = sourceUri,
            fileSizeBytes = rawBytes.size.toLong(),
            sha256 = BinaryUtils.sha256Hex(rawBytes),
            magicHex = magicHex,
            headerHexPreview = headerHexPreview,
            headerAsciiPreview = headerAsciiPreview,
            detectedSignature = scanned.detectedSignature,
            formatVersionHint = scanned.formatVersionHint,
            compressionType = scanned.primaryCompression,
            totalChunks = chunks.size,
            decompressedTotalBytes = decompressedTotal,
            validationStatus = status,
            validationMessages = allWarnings,
            lastModifiedMillis = lastModifiedMillis,
            isOriginalProtected = true
        )

        val document = FmvDocument(
            metadata = metadata,
            rawFileBytes = rawBytes,
            headerBytes = scanned.headerBytes,
            chunks = chunks,
            trailingBytes = scanned.trailingBytes,
            players = decoded.players,
            clubs = decoded.clubs,
            staff = decoded.staff,
            competitions = decoded.competitions,
            nations = decoded.nations,
            transfers = decoded.transfers,
            extractedStrings = decoded.extractedStrings,
            originalSnapshotPlayers = decoded.players.associateBy { it.id },
            originalSnapshotClubs = decoded.clubs.associateBy { it.id },
            originalSnapshotStaff = decoded.staff.associateBy { it.id },
            originalSnapshotCompetitions = decoded.competitions.associateBy { it.id },
            originalSnapshotNations = decoded.nations.associateBy { it.id }
        )

        return ParsedFmvResult(document = document, chunkGaps = chunkGaps)
    }
}
