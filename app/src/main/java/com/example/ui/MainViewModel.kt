package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BackupEntry
import com.example.data.EditorSettings
import com.example.data.FieldEditSpec
import com.example.data.SaveRepository
import com.example.data.SettingsRepository
import com.example.data.local.EditLogEntity
import com.example.data.local.SaveHistoryEntity
import com.example.domain.model.ClubEntity
import com.example.domain.model.CompetitionEntity
import com.example.domain.model.FmvDocument
import com.example.domain.model.NationEntity
import com.example.domain.model.PatchOperation
import com.example.domain.model.PlayerEntity
import com.example.domain.model.SaveComparisonResult
import com.example.domain.model.StaffEntity
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UiBannerMessage(
    val text: String,
    val isError: Boolean = false
)

data class PlayerFilterState(
    val query: String = "",
    val nationality: String = "All",
    val position: String = "All",
    val clubName: String = "All",
    val minAvgAttribute: Int = 0
)

class MainViewModel(
    private val saveRepository: SaveRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val activeDocument: StateFlow<FmvDocument?> = saveRepository.activeDocument
    val pendingPatches: StateFlow<List<PatchOperation>> = saveRepository.pendingPatches
    val backups: StateFlow<List<BackupEntry>> = saveRepository.backups
    val comparisonResult: StateFlow<SaveComparisonResult?> = saveRepository.comparisonResult

    val settings: StateFlow<EditorSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = EditorSettings()
    )

    val saveHistory: StateFlow<List<SaveHistoryEntity>> = saveRepository.saveHistory
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val editLogs: StateFlow<List<EditLogEntity>> = saveRepository.editLogs
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _bannerMessage = MutableStateFlow<UiBannerMessage?>(null)
    val bannerMessage: StateFlow<UiBannerMessage?> = _bannerMessage.asStateFlow()

    private val _playerFilter = MutableStateFlow(PlayerFilterState())
    val playerFilter: StateFlow<PlayerFilterState> = _playerFilter.asStateFlow()

    private val _clubQuery = MutableStateFlow("")
    val clubQuery: StateFlow<String> = _clubQuery.asStateFlow()

    private val _staffQuery = MutableStateFlow("")
    val staffQuery: StateFlow<String> = _staffQuery.asStateFlow()

    private val _competitionQuery = MutableStateFlow("")
    val competitionQuery: StateFlow<String> = _competitionQuery.asStateFlow()

    private val _nationQuery = MutableStateFlow("")
    val nationQuery: StateFlow<String> = _nationQuery.asStateFlow()

    private val _stringSearchQuery = MutableStateFlow("")
    val stringSearchQuery: StateFlow<String> = _stringSearchQuery.asStateFlow()

    val filteredPlayers: StateFlow<List<PlayerEntity>> = combine(
        activeDocument,
        _playerFilter
    ) { doc, filter ->
        val list = doc?.players.orEmpty()
        val q = filter.query.trim().lowercase()
        list.filter { p ->
            val matchesQuery = q.isEmpty() ||
                p.fullName.lowercase().contains(q) ||
                p.id.toString() == q ||
                p.currentClubName.lowercase().contains(q)
            val matchesNat = filter.nationality == "All" || p.nationality.equals(filter.nationality, ignoreCase = true)
            val matchesPos = filter.position == "All" || p.position.contains(filter.position, ignoreCase = true)
            val matchesClub = filter.clubName == "All" || p.currentClubName.equals(filter.clubName, ignoreCase = true)
            val avgAttr = (p.technical.passing + p.mental.decisions + p.physical.pace) / 3
            val matchesMin = filter.minAvgAttribute == 0 || avgAttr >= filter.minAvgAttribute
            matchesQuery && matchesNat && matchesPos && matchesClub && matchesMin
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredClubs: StateFlow<List<ClubEntity>> = combine(activeDocument, _clubQuery) { doc, q ->
        val query = q.trim().lowercase()
        doc?.clubs.orEmpty().filter { c ->
            query.isEmpty() || c.name.lowercase().contains(query) || c.id.toString() == query || c.nationName.lowercase().contains(query)
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredStaff: StateFlow<List<StaffEntity>> = combine(activeDocument, _staffQuery) { doc, q ->
        val query = q.trim().lowercase()
        doc?.staff.orEmpty().filter { s ->
            query.isEmpty() || s.fullName.lowercase().contains(query) || s.id.toString() == query || s.jobRole.lowercase().contains(query)
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredCompetitions: StateFlow<List<CompetitionEntity>> = combine(activeDocument, _competitionQuery) { doc, q ->
        val query = q.trim().lowercase()
        doc?.competitions.orEmpty().filter { c ->
            query.isEmpty() || c.name.lowercase().contains(query) || c.id.toString() == query || c.nationName.lowercase().contains(query)
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredNations: StateFlow<List<NationEntity>> = combine(activeDocument, _nationQuery) { doc, q ->
        val query = q.trim().lowercase()
        doc?.nations.orEmpty().filter { n ->
            query.isEmpty() || n.name.lowercase().contains(query) || n.id.toString() == query
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            runCatching { saveRepository.refreshBackups() }
        }
    }

    fun dismissBanner() {
        _bannerMessage.value = null
    }

    fun updatePlayerFilter(transform: (PlayerFilterState) -> PlayerFilterState) {
        _playerFilter.value = transform(_playerFilter.value)
    }

    fun updateClubQuery(q: String) { _clubQuery.value = q }
    fun updateStaffQuery(q: String) { _staffQuery.value = q }
    fun updateCompetitionQuery(q: String) { _competitionQuery.value = q }
    fun updateNationQuery(q: String) { _nationQuery.value = q }
    fun updateStringSearchQuery(q: String) { _stringSearchQuery.value = q }

    fun openSaveUri(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = saveRepository.openSaveFromUri(uri, settings.value.autoBackupEnabled)
            _isBusy.value = false
            result.fold(
                onSuccess = { doc ->
                    _bannerMessage.value = UiBannerMessage(
                        "Loaded ${doc.metadata.fileName} (${doc.metadata.totalChunks} chunk(s), ${doc.metadata.validationStatus.name})"
                    )
                },
                onFailure = { err ->
                    _bannerMessage.value = UiBannerMessage(err.message ?: "Failed to open .fmv file", isError = true)
                }
            )
        }
    }

    fun compareWithUri(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = saveRepository.compareWithUri(uri)
            _isBusy.value = false
            result.fold(
                onSuccess = { diff ->
                    _bannerMessage.value = UiBannerMessage(
                        if (diff.identicalFiles) "Both files are byte-for-byte identical."
                        else "Diff complete: ${diff.chunkDiffs.size} changed chunk(s), ${diff.totalChangedBytes} bytes changed."
                    )
                },
                onFailure = { err ->
                    _bannerMessage.value = UiBannerMessage(err.message ?: "Comparison failed", isError = true)
                }
            )
        }
    }

    fun exportSaveUri(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = saveRepository.exportToUri(
                targetUri = uri,
                createAutoBackup = settings.value.autoBackupEnabled,
                strictValidation = settings.value.strictValidationEnabled
            )
            _isBusy.value = false
            result.fold(
                onSuccess = { outcome ->
                    _bannerMessage.value = UiBannerMessage(
                        outcome.messages.firstOrNull() ?: "Exported & verified successfully."
                    )
                },
                onFailure = { err ->
                    _bannerMessage.value = UiBannerMessage(err.message ?: "Export failed", isError = true)
                }
            )
        }
    }

    fun createManualBackup() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = saveRepository.createManualBackup()
            _isBusy.value = false
            res.fold(
                onSuccess = { _bannerMessage.value = UiBannerMessage("Backup created: ${it.fileName}") },
                onFailure = { _bannerMessage.value = UiBannerMessage(it.message ?: "Backup failed", isError = true) }
            )
        }
    }

    fun restoreBackup(entry: BackupEntry) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = saveRepository.openBackupFile(entry)
            _isBusy.value = false
            res.fold(
                onSuccess = { _bannerMessage.value = UiBannerMessage("Restored backup: ${entry.fileName}") },
                onFailure = { _bannerMessage.value = UiBannerMessage(it.message ?: "Restore failed", isError = true) }
            )
        }
    }

    fun deleteBackup(entry: BackupEntry) {
        viewModelScope.launch {
            saveRepository.deleteBackup(entry)
            _bannerMessage.value = UiBannerMessage("Removed backup ${entry.fileName}")
        }
    }

    fun savePlayer(updated: PlayerEntity, changedFields: List<FieldEditSpec>) {
        viewModelScope.launch {
            val res = saveRepository.updatePlayer(updated, changedFields, settings.value.strictValidationEnabled)
            if (res.isValid) {
                _bannerMessage.value = UiBannerMessage("Saved changes for ${updated.fullName}")
            } else {
                _bannerMessage.value = UiBannerMessage(res.errors.firstOrNull() ?: "Validation error", isError = true)
            }
        }
    }

    fun saveClub(updated: ClubEntity, changedFields: List<FieldEditSpec>) {
        viewModelScope.launch {
            val res = saveRepository.updateClub(updated, changedFields, settings.value.strictValidationEnabled)
            if (res.isValid) {
                _bannerMessage.value = UiBannerMessage("Saved changes for ${updated.name}")
            } else {
                _bannerMessage.value = UiBannerMessage(res.errors.firstOrNull() ?: "Validation error", isError = true)
            }
        }
    }

    fun saveStaff(updated: StaffEntity, changedFields: List<FieldEditSpec>) {
        viewModelScope.launch {
            saveRepository.updateStaff(updated, changedFields)
            _bannerMessage.value = UiBannerMessage("Saved changes for ${updated.fullName}")
        }
    }

    fun saveCompetition(updated: CompetitionEntity, changedFields: List<FieldEditSpec>) {
        viewModelScope.launch {
            saveRepository.updateCompetition(updated, changedFields)
            _bannerMessage.value = UiBannerMessage("Saved changes for ${updated.name}")
        }
    }

    fun saveNation(updated: NationEntity, changedFields: List<FieldEditSpec>) {
        viewModelScope.launch {
            saveRepository.updateNation(updated, changedFields)
            _bannerMessage.value = UiBannerMessage("Saved changes for ${updated.name}")
        }
    }

    fun transferPlayer(
        player: PlayerEntity,
        targetClub: ClubEntity?,
        fee: Int,
        status: String,
        date: String
    ) {
        viewModelScope.launch {
            saveRepository.transferPlayer(player, targetClub, fee, status, date)
            val dest = targetClub?.name ?: "Free Agent"
            _bannerMessage.value = UiBannerMessage("Transferred ${player.fullName} to $dest")
        }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch { settingsRepository.setThemePreference(theme) }
    }

    fun setAutoBackup(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoBackupEnabled(enabled) }
    }

    fun setStrictValidation(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setStrictValidationEnabled(enabled) }
    }

    class Factory(
        private val saveRepository: SaveRepository,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(saveRepository, settingsRepository) as T
        }
    }
}
