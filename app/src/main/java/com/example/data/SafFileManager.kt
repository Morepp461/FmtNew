package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.engine.BinaryUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class SafReadResult(
    val fileName: String,
    val bytes: ByteArray,
    val lastModifiedMillis: Long
)

class SafFileManager(private val context: Context) {

    suspend fun readDocument(uri: Uri): SafReadResult = withContext(Dispatchers.IO) {
        val fileName = resolveDisplayName(uri)
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Unable to open selected save file stream.")
        SafReadResult(
            fileName = fileName,
            bytes = bytes,
            lastModifiedMillis = System.currentTimeMillis()
        )
    }

    suspend fun writeDocumentAtomically(
        targetUri: Uri,
        bytes: ByteArray,
        expectedSha256: String
    ) = withContext(Dispatchers.IO) {
        val tempStage = File(context.cacheDir, "fmv_export_stage_${System.currentTimeMillis()}.tmp")
        try {
            tempStage.writeBytes(bytes)
            val stagedSha = BinaryUtils.sha256Hex(tempStage.readBytes())
            check(stagedSha == expectedSha256) { "Export staging SHA-256 verification failed." }

            context.contentResolver.openOutputStream(targetUri, "wt")?.use { outStream ->
                tempStage.inputStream().use { inStream ->
                    inStream.copyTo(outStream)
                }
                outStream.flush()
            } ?: throw IllegalStateException("Unable to open destination file output stream.")
        } finally {
            if (tempStage.exists()) tempStage.delete()
        }
    }

    fun resolveDisplayName(uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "save.fmv"
    }
}
