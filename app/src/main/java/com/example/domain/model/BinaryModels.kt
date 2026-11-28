package com.example.domain.model

enum class CompressionType {
    ZLIB,
    ZSTD,
    GZIP,
    UNCOMPRESSED,
    MIXED,
    UNKNOWN
}

enum class FieldDataType {
    UINT8,
    INT16_LE,
    INT32_LE,
    INT64_LE,
    UTF8_FIXED,
    UTF16_LE_FIXED
}

enum class DataSourceConfidence {
    STRUCTURED_RECORD,
    SCANNED_BLOCK,
    STRING_EXTRACTED
}

enum class SaveValidationStatus {
    VALID,
    VALID_WITH_WARNINGS,
    UNMAPPED_FORMAT,
    CORRUPTED
}

enum class EntityCategory {
    PLAYER,
    CLUB,
    STAFF,
    COMPETITION,
    NATION,
    CONTRACT,
    TRANSFER,
    FINANCE,
    BINARY_CHUNK
}

data class FieldBinding(
    val chunkIndex: Int,
    val offset: Int,
    val dataType: FieldDataType,
    val byteLength: Int
)

data class ChunkInfo(
    val index: Int,
    val compressedOffset: Int,
    val compressedLength: Int,
    val uncompressedLength: Int,
    val compressionType: CompressionType,
    val zlibHeaderHex: String,
    val compressionLevel: Int,
    val computedAdler32: Long,
    val trailerAdler32: Long,
    val adlerValid: Boolean,
    val memberName: String? = null
)

data class BinaryStringHit(
    val chunkIndex: Int,
    val offset: Int,
    val text: String,
    val encoding: String
)

data class SaveMetadata(
    val fileName: String,
    val sourceUri: String?,
    val fileSizeBytes: Long,
    val sha256: String,
    val magicHex: String,
    val headerHexPreview: String,
    val headerAsciiPreview: String,
    val detectedSignature: String,
    val formatVersionHint: String,
    val compressionType: CompressionType,
    val totalChunks: Int,
    val decompressedTotalBytes: Long,
    val validationStatus: SaveValidationStatus,
    val validationMessages: List<String>,
    val lastModifiedMillis: Long,
    val isOriginalProtected: Boolean = true
)

data class PatchOperation(
    val id: String,
    val category: EntityCategory,
    val entityId: Int,
    val entityName: String,
    val fieldKey: String,
    val fieldLabel: String,
    val originalValue: String,
    val newValue: String,
    val binding: FieldBinding?,
    val timestampMillis: Long
)

data class ChunkDiffItem(
    val chunkIndex: Int,
    val status: String,
    val sizeDelta: Int,
    val changedByteCount: Int,
    val firstDiffOffset: Int?,
    val beforeHexPreview: String,
    val afterHexPreview: String,
    val nearbyStrings: List<String>
)

data class SaveComparisonResult(
    val primaryName: String,
    val secondaryName: String,
    val primarySize: Long,
    val secondarySize: Long,
    val primarySha256: String,
    val secondarySha256: String,
    val identicalFiles: Boolean,
    val headerDiffOffsets: List<Int>,
    val chunkDiffs: List<ChunkDiffItem>,
    val totalChangedBytes: Long
)
