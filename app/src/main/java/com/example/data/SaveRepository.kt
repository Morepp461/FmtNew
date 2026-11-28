package com.example.data

import android.net.Uri
import com.example.data.local.EditLogEntity
import com.example.data.local.HistoryDao
import com.example.data.local.SaveHistoryEntity
import com.example.domain.model.ClubEntity
import com.example.domain.model.CompetitionEntity
import com.example.domain.model.EntityCategory
import com.example.domain.model.FmvDocument
import com.example.domain.model.NationEntity
import com.example.domain.model.PatchOperation
import com.example.domain.model.PlayerEntity
import com.example.domain.model.SaveComparisonResult
import com.example.domain.model.StaffEntity
import com.example.domain.model.TransferRecord
import com.example.domain.validation.ValidationEngine
import com.example.domain.validation.ValidationResult
import com.example.engine.FmvDiffEngine
import com.example.engine.FmvParser
import com.example.engine.FmvSerializer
import com.example.engine.SerializationOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.UUID

class SaveRepository(
    private val safFileManager: SafFileManager,
    private val backupEngine: BackupEngine,
    private val historyDao: HistoryDao
) {
    private val _activeDocument = MutableStateFlow<FmvDocument?>(null)
    val activeDocument: StateFlow<FmvDocument?> = _activeDocument.asStateFlow()

    private var activeChunkGaps: List<ByteArray> = emptyList()

    private val _pendingPatches = MutableStateFlow<List<PatchOperation>>(emptyList())
    val pendingPatches: StateFlow<List<PatchOperation>> = _pendingPatches.asStateFlow()

    private val _redoStack = MutableStateFlow<List<PatchOperation>>(emptyList())
    val canRedo: StateFlow<Boolean> = MutableStateFlow(false).apply {
        // updated whenever _redoStack changes
    }

    private val _backups = MutableStateFlow<List<BackupEntry>>(emptyList())
    val backups: StateFlow<List<BackupEntry>> = _backups.asStateFlow()

    private val _comparisonResult = MutableStateFlow<SaveComparisonResult?>(null)
    val comparisonResult: StateFlow<SaveComparisonResult?> = _comparisonResult.asStateFlow()

    val saveHistory: Flow<List<SaveHistoryEntity>> = historyDao.observeSaveHistory()
    val editLogs: Flow<List<EditLogEntity>> = historyDao.observeEditLogs()

    suspend fun refreshBackups() {
        _backups.value = backupEngine.listBackups()
    }

    suspend fun openSaveFromUri(uri: Uri, createAutoBackup: Boolean): Result<FmvDocument> =
        withContext(Dispatchers.IO) {
            runCatching {
                val read = safFileManager.readDocument(uri)
                loadSaveBytes(
                    fileName = read.fileName,
                    sourceUri = uri.toString(),
                    rawBytes = read.bytes,
                    lastModifiedMillis = read.lastModifiedMillis,
                    createAutoBackup = createAutoBackup,
                    actionType = "IMPORTED"
                )
            }
        }

    suspend fun openBackupFile(backup: BackupEntry): Result<FmvDocument> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = backupEngine.readBackupBytes(backup.absolutePath)
                    ?: throw IllegalStateException("Backup file could not be read.")
                loadSaveBytes(
                    fileName = backup.fileName,
                    sourceUri = null,
                    rawBytes = bytes,
                    lastModifiedMillis = backup.createdAtMillis,
                    createAutoBackup = false,
                    actionType = "BACKUP_RESTORED"
                )
            }
        }

    suspend fun loadSaveBytes(
        fileName: String,
        sourceUri: String?,
        rawBytes: ByteArray,
        lastModifiedMillis: Long = System.currentTimeMillis(),
        createAutoBackup: Boolean = true,
        actionType: String = "IMPORTED"
    ): FmvDocument {
        if (createAutoBackup) {
            backupEngine.createBackup(fileName, rawBytes)
            refreshBackups()
        }

        val parsed = FmvParser.parse(
            fileName = fileName,
            sourceUri = sourceUri,
            rawBytes = rawBytes,
            lastModifiedMillis = lastModifiedMillis
        )
        activeChunkGaps = parsed.chunkGaps
        _activeDocument.value = parsed.document
        _pendingPatches.value = emptyList()
        _redoStack.value = emptyList()

        historyDao.insertSaveHistory(
            SaveHistoryEntity(
                fileName = parsed.document.metadata.fileName,
                sha256Prefix = parsed.document.metadata.sha256.take(12),
                fileSizeBytes = parsed.document.metadata.fileSizeBytes,
                compressionType = parsed.document.metadata.compressionType.name,
                validationStatus = parsed.document.metadata.validationStatus.name,
                playerCount = parsed.document.players.size,
                clubCount = parsed.document.clubs.size,
                staffCount = parsed.document.staff.size,
                actionType = actionType,
                timestampMillis = System.currentTimeMillis()
            )
        )
        return parsed.document
    }

    suspend fun compareWithUri(secondaryUri: Uri): Result<SaveComparisonResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val primary = _activeDocument.value
                    ?: throw IllegalStateException("Open a primary .fmv save first before comparing.")
                val read = safFileManager.readDocument(secondaryUri)
                val secondary = FmvParser.parse(
                    fileName = read.fileName,
                    sourceUri = secondaryUri.toString(),
                    rawBytes = read.bytes,
                    lastModifiedMillis = read.lastModifiedMillis
                ).document
                val diff = FmvDiffEngine.compare(primary, secondary)
                _comparisonResult.value = diff
                diff
            }
        }

    fun compareDocuments(primary: FmvDocument, secondary: FmvDocument): SaveComparisonResult {
        val diff = FmvDiffEngine.compare(primary, secondary)
        _comparisonResult.value = diff
        return diff
    }

    suspend fun updatePlayer(
        updated: PlayerEntity,
        changedFields: List<FieldEditSpec>,
        strictValidation: Boolean
    ): ValidationResult {
        val doc = _activeDocument.value ?: return ValidationResult(false, listOf("No save loaded."))
        val validation = ValidationEngine.validatePlayer(updated, strictValidation)
        if (!validation.isValid) return validation

        val newPlayers = doc.players.map { if (it.id == updated.id) updated else it }
        _activeDocument.value = doc.copy(players = newPlayers)

        recordPatches(
            category = EntityCategory.PLAYER,
            entityId = updated.id,
            entityName = updated.fullName,
            bindings = updated.fieldBindings,
            changedFields = changedFields,
            saveFileName = doc.metadata.fileName
        )
        return validation
    }

    suspend fun updateClub(
        updated: ClubEntity,
        changedFields: List<FieldEditSpec>,
        strictValidation: Boolean
    ): ValidationResult {
        val doc = _activeDocument.value ?: return ValidationResult(false, listOf("No save loaded."))
        val validation = ValidationEngine.validateClub(updated, strictValidation)
        if (!validation.isValid) return validation

        val newClubs = doc.clubs.map { if (it.id == updated.id) updated else it }
        _activeDocument.value = doc.copy(clubs = newClubs)

        recordPatches(
            category = EntityCategory.CLUB,
            entityId = updated.id,
            entityName = updated.name,
            bindings = updated.fieldBindings,
            changedFields = changedFields,
            saveFileName = doc.metadata.fileName
        )
        return validation
    }

    suspend fun updateStaff(
        updated: StaffEntity,
        changedFields: List<FieldEditSpec>
    ): ValidationResult {
        val doc = _activeDocument.value ?: return ValidationResult(false, listOf("No save loaded."))
        val newStaff = doc.staff.map { if (it.id == updated.id) updated else it }
        _activeDocument.value = doc.copy(staff = newStaff)

        recordPatches(
            category = EntityCategory.STAFF,
            entityId = updated.id,
            entityName = updated.fullName,
            bindings = updated.fieldBindings,
            changedFields = changedFields,
            saveFileName = doc.metadata.fileName
        )
        return ValidationResult(true)
    }

    suspend fun updateCompetition(
        updated: CompetitionEntity,
        changedFields: List<FieldEditSpec>
    ): ValidationResult {
        val doc = _activeDocument.value ?: return ValidationResult(false, listOf("No save loaded."))
        val newComps = doc.competitions.map { if (it.id == updated.id) updated else it }
        _activeDocument.value = doc.copy(competitions = newComps)

        recordPatches(
            category = EntityCategory.COMPETITION,
            entityId = updated.id,
            entityName = updated.name,
            bindings = updated.fieldBindings,
            changedFields = changedFields,
            saveFileName = doc.metadata.fileName
        )
        return ValidationResult(true)
    }

    suspend fun updateNation(
        updated: NationEntity,
        changedFields: List<FieldEditSpec>
    ): ValidationResult {
        val doc = _activeDocument.value ?: return ValidationResult(false, listOf("No save loaded."))
        val newNations = doc.nations.map { if (it.id == updated.id) updated else it }
        _activeDocument.value = doc.copy(nations = newNations)

        recordPatches(
            category = EntityCategory.NATION,
            entityId = updated.id,
            entityName = updated.name,
            bindings = updated.fieldBindings,
            changedFields = changedFields,
            saveFileName = doc.metadata.fileName
        )
        return ValidationResult(true)
    }

    suspend fun transferPlayer(
        player: PlayerEntity,
        targetClub: ClubEntity?, // null = Free Agent
        transferValue: Int,
        transferStatus: String,
        transferDate: String
    ): ValidationResult {
        val doc = _activeDocument.value ?: return ValidationResult(false, listOf("No save loaded."))
        val newClubId = targetClub?.id ?: 0
        val newClubName = targetClub?.name ?: "Free Agent"

        val updatedPlayer = player.copy(
            currentClubId = newClubId,
            currentClubName = newClubName,
            transferValue = transferValue,
            transferStatus = transferStatus
        )
        val newPlayers = doc.players.map { if (it.id == player.id) updatedPlayer else it }
        val newTransfer = TransferRecord(
            id = (doc.transfers.maxOfOrNull { it.id } ?: 0) + 1,
            playerId = player.id,
            playerName = player.fullName,
            fromClubId = player.currentClubId,
            fromClubName = player.currentClubName,
            toClubId = newClubId,
            toClubName = newClubName,
            transferValue = transferValue,
            transferStatus = transferStatus,
            transferDate = transferDate
        )
        _activeDocument.value = doc.copy(
            players = newPlayers,
            transfers = listOf(newTransfer) + doc.transfers
        )

        recordPatches(
            category = EntityCategory.TRANSFER,
            entityId = player.id,
            entityName = player.fullName,
            bindings = player.fieldBindings,
            changedFields = listOf(
                FieldEditSpec("currentClubId", "Club ID", player.currentClubId.toString(), newClubId.toString()),
                FieldEditSpec("currentClubName", "Club", player.currentClubName, newClubName),
                FieldEditSpec("transferValue", "Transfer Value", player.transferValue.toString(), transferValue.toString()),
                FieldEditSpec("transferStatus", "Transfer Status", player.transferStatus, transferStatus)
            ),
            saveFileName = doc.metadata.fileName
        )
        return ValidationResult(true)
    }

    private suspend fun recordPatches(
        category: EntityCategory,
        entityId: Int,
        entityName: String,
        bindings: Map<String, com.example.domain.model.FieldBinding>,
        changedFields: List<FieldEditSpec>,
        saveFileName: String
    ) {
        val current = _pendingPatches.value.toMutableList()
        val now = System.currentTimeMillis()
        for (edit in changedFields) {
            if (edit.oldValue == edit.newValue) continue
            val binding = bindings[edit.fieldKey]
            // Replace existing pending patch for same entity+field to keep final delta clean
            current.removeAll { it.category == category && it.entityId == entityId && it.fieldKey == edit.fieldKey }
            current.add(
                PatchOperation(
                    id = UUID.randomUUID().toString(),
                    category = category,
                    entityId = entityId,
                    entityName = entityName,
                    fieldKey = edit.fieldKey,
                    fieldLabel = edit.fieldLabel,
                    originalValue = edit.oldValue,
                    newValue = edit.newValue,
                    binding = binding,
                    timestampMillis = now
                )
            )
            historyDao.insertEditLog(
                EditLogEntity(
                    saveFileName = saveFileName,
                    entityCategory = category.name,
                    entityName = entityName,
                    fieldLabel = edit.fieldLabel,
                    originalValue = edit.oldValue,
                    newValue = edit.newValue,
                    binaryOffsetDesc = binding?.let { "Chunk #${it.chunkIndex} @ 0x${it.offset.toString(16).uppercase()}" }
                        ?: "In-memory",
                    timestampMillis = now
                )
            )
        }
        _pendingPatches.value = current
        _redoStack.value = emptyList()
    }

    fun undoLastPatch(): Boolean {
        val current = _pendingPatches.value
        if (current.isEmpty()) return false
        val last = current.last()
        _pendingPatches.value = current.dropLast(1)
        _redoStack.value = _redoStack.value + last
        return true
    }

    suspend fun exportToUri(
        targetUri: Uri,
        createAutoBackup: Boolean,
        strictValidation: Boolean
    ): Result<SerializationOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val doc = _activeDocument.value
                ?: throw IllegalStateException("No active save loaded to export.")
            val validation = ValidationEngine.validateDocumentForExport(
                document = doc,
                patches = _pendingPatches.value,
                strict = strictValidation
            )
            if (!validation.isValid) {
                throw IllegalStateException("Validation failed: ${validation.errors.firstOrNull()}")
            }

            if (createAutoBackup) {
                backupEngine.createBackup(doc.metadata.fileName, doc.rawFileBytes)
                refreshBackups()
            }

            val targetName = safFileManager.resolveDisplayName(targetUri)
            val outcome = FmvSerializer.serializeAndVerify(
                document = doc,
                chunkGaps = activeChunkGaps,
                patches = _pendingPatches.value,
                targetFileName = targetName
            )
            if (!outcome.success) {
                throw IllegalStateException(outcome.messages.joinToString("; "))
            }

            safFileManager.writeDocumentAtomically(
                targetUri = targetUri,
                bytes = outcome.outputBytes,
                expectedSha256 = outcome.outputSha256
            )

            historyDao.insertSaveHistory(
                SaveHistoryEntity(
                    fileName = targetName,
                    sha256Prefix = outcome.outputSha256.take(12),
                    fileSizeBytes = outcome.outputBytes.size.toLong(),
                    compressionType = doc.metadata.compressionType.name,
                    validationStatus = outcome.reParsedDocument?.metadata?.validationStatus?.name ?: "VALID",
                    playerCount = outcome.reParsedDocument?.players?.size ?: doc.players.size,
                    clubCount = outcome.reParsedDocument?.clubs?.size ?: doc.clubs.size,
                    staffCount = outcome.reParsedDocument?.staff?.size ?: doc.staff.size,
                    actionType = "EXPORTED",
                    timestampMillis = System.currentTimeMillis()
                )
            )
            outcome
        }
    }

    suspend fun createManualBackup(): Result<BackupEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val doc = _activeDocument.value
                ?: throw IllegalStateException("No save file currently open.")
            val entry = backupEngine.createBackup(doc.metadata.fileName, doc.rawFileBytes)
            refreshBackups()
            entry
        }
    }

    suspend fun deleteBackup(entry: BackupEntry) {
        backupEngine.deleteBackup(entry.absolutePath)
        refreshBackups()
    }
}

data class FieldEditSpec(
    val fieldKey: String,
    val fieldLabel: String,
    val oldValue: String,
    val newValue: String
)
