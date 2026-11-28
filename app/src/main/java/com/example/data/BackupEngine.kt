package com.example.data

import android.content.Context
import com.example.engine.BinaryUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class BackupEntry(
    val fileName: String,
    val absolutePath: String,
    val sizeBytes: Long,
    val createdAtMillis: Long,
    val sha256Prefix: String
)

class BackupEngine(private val context: Context) {

    private val backupDir: File
        get() = File(context.filesDir, "fmv_backups").apply { if (!exists()) mkdirs() }

    suspend fun createBackup(originalFileName: String, rawBytes: ByteArray): BackupEntry =
        withContext(Dispatchers.IO) {
            val safeBase = originalFileName
                .substringBeforeLast(".")
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .take(40)
            val stamp = System.currentTimeMillis()
            val targetName = "${safeBase}_backup_${stamp}.fmv"
            val tempFile = File(backupDir, "$targetName.tmp")
            val finalFile = File(backupDir, targetName)

            tempFile.writeBytes(rawBytes)
            val writtenSha = BinaryUtils.sha256Hex(tempFile.readBytes())
            val expectedSha = BinaryUtils.sha256Hex(rawBytes)
            check(writtenSha == expectedSha) { "Backup integrity check failed during atomic write" }

            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }

            BackupEntry(
                fileName = finalFile.name,
                absolutePath = finalFile.absolutePath,
                sizeBytes = finalFile.length(),
                createdAtMillis = finalFile.lastModified(),
                sha256Prefix = expectedSha.take(12)
            )
        }

    suspend fun listBackups(): List<BackupEntry> = withContext(Dispatchers.IO) {
        backupDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".fmv") }
            ?.sortedByDescending { it.lastModified() }
            ?.map { file ->
                val sha = runCatching { BinaryUtils.sha256Hex(file.readBytes()).take(12) }.getOrDefault("unknown")
                BackupEntry(
                    fileName = file.name,
                    absolutePath = file.absolutePath,
                    sizeBytes = file.length(),
                    createdAtMillis = file.lastModified(),
                    sha256Prefix = sha
                )
            }
            .orEmpty()
    }

    suspend fun readBackupBytes(absolutePath: String): ByteArray? = withContext(Dispatchers.IO) {
        val file = File(absolutePath)
        if (file.exists() && file.canonicalPath.startsWith(backupDir.canonicalPath)) {
            file.readBytes()
        } else null
    }

    suspend fun deleteBackup(absolutePath: String): Boolean = withContext(Dispatchers.IO) {
        val file = File(absolutePath)
        if (file.exists() && file.canonicalPath.startsWith(backupDir.canonicalPath)) {
            file.delete()
        } else false
    }
}
