package com.example.hello.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.hello.data.preferences.CheckInDigestFrequency
import com.example.hello.data.preferences.UserPreferencesRepository
import com.example.hello.platform.notification.CheckInDigestScheduler
import com.example.hello.data.repository.CaptureFlowRepository
import com.example.hello.data.repository.ContactRepository
import com.example.hello.domain.model.CaptureComponent
import com.example.hello.domain.model.CaptureComponentType
import com.example.hello.domain.model.FlowPreset
import com.example.hello.domain.model.RelationshipTerminology
import com.example.hello.domain.model.Tag
import com.example.hello.platform.portability.BackupSnapshotCodec
import com.example.hello.platform.portability.BackupUriIo
import com.example.hello.platform.portability.ExportDataWorker
import com.example.hello.platform.portability.RestoreMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class SettingsViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val contactRepository: ContactRepository,
    private val workManager: WorkManager? = null,
    private val captureFlowRepository: CaptureFlowRepository = CaptureFlowRepository(contactRepository.database),
    private val backupUriIo: BackupUriIo? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        // Collect preferences from repository
        viewModelScope.launch {
            preferencesRepository.userPreferencesFlow.collect { prefs ->
                contactRepository.setDefaultNotificationTime(prefs.notificationHour, prefs.notificationMinute)
                contactRepository.setDefaultSnoozeDays(prefs.defaultSnoozeDays)
                contactRepository.setSerendipityPromptsEnabled(prefs.serendipityPromptsEnabled)
                _uiState.update {
                    it.copy(
                        userName = prefs.userName,
                        terminology = prefs.preferredTerminology,
                        themeMode = prefs.themeMode,
                        themeStyle = prefs.themeStyle,
                        firstDayOfWeek = prefs.firstDayOfWeek,
                        dynamicColor = prefs.dynamicColor,
                        reduceAnimations = prefs.reduceAnimations,
                        notificationHour = prefs.notificationHour,
                        notificationMinute = prefs.notificationMinute,
                        defaultSnoozeDays = prefs.defaultSnoozeDays,
                        checkInDigestFrequency = prefs.checkInDigestFrequency,
                        checkInDigestWeekday = prefs.checkInDigestWeekday,
                        serendipityPromptsEnabled = prefs.serendipityPromptsEnabled,
                        hapticsEnabled = prefs.hapticsEnabled,
                        activeFlowPresetId = prefs.activeFlowPresetId,
                        selectedEditingPresetId = prefs.activeFlowPresetId
                    )
                }
            }
        }

        // Collect tags from ContactRepository
        viewModelScope.launch {
            contactRepository.tags.collect { tags ->
                _uiState.update { it.copy(tags = tags) }
            }
        }

        // Collect live on-device DB stats
        viewModelScope.launch {
            combine(
                contactRepository.contacts,
                contactRepository.encounters,
                contactRepository.followUps,
                contactRepository.tags
            ) { contacts, encounters, followUps, tags ->
                DatabaseStats(
                    contactsCount = contacts.size,
                    encountersCount = encounters.size,
                    upcomingRemindersCount = followUps.count { !it.isDone },
                    tagsCount = tags.size
                )
            }.collect { stats ->
                _uiState.update { it.copy(databaseStats = stats) }
            }
        }

        // Observe Export Bundle WorkManager status
        if (workManager != null) {
            viewModelScope.launch {
                var sawRunning = false
                workManager.getWorkInfosByTagFlow(ExportDataWorker.WORK_TAG_EXPORT).collect { infos ->
                    val latest = infos.lastOrNull()
                    val active = infos.any {
                        it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.RUNNING
                    }
                    if (active) {
                        sawRunning = true
                    }
                    _uiState.update { state ->
                        val completionMessage = when {
                            sawRunning && !active && latest?.state == WorkInfo.State.SUCCEEDED -> {
                                sawRunning = false
                                val exportedContacts = latest.outputData.getInt(ExportDataWorker.KEY_CONTACT_COUNT, 0)
                                "Export Bundle ready ($exportedContacts contacts)"
                            }
                            sawRunning && !active && latest?.state == WorkInfo.State.FAILED -> {
                                sawRunning = false
                                latest.outputData.getString(ExportDataWorker.KEY_ERROR) ?: "Export Bundle failed"
                            }
                            else -> state.userMessage
                        }
                        state.copy(isExporting = active, userMessage = completionMessage)
                    }
                }
            }
        }

        // Collect presets from CaptureFlowRepository
        viewModelScope.launch {
            captureFlowRepository.presets.collect { presets ->
                _uiState.update { state ->
                    val defaultSelect = state.selectedEditingPresetId.ifBlank { state.activeFlowPresetId }
                    state.copy(
                        flowPresets = presets,
                        selectedEditingPresetId = if (presets.any { it.id == defaultSelect }) defaultSelect else presets.firstOrNull()?.id ?: "preset_default"
                    )
                }
            }
        }
    }

    fun onEvent(event: SettingsUiEvent) {
        when (event) {
            SettingsUiEvent.OnOpenEditNameDialog -> {
                _uiState.update { it.copy(isEditingName = true) }
            }

            SettingsUiEvent.OnDismissEditNameDialog -> {
                _uiState.update { it.copy(isEditingName = false) }
            }

            is SettingsUiEvent.OnSaveUserName -> {
                val trimmed = event.newName.trim()
                if (trimmed.isNotEmpty()) {
                    viewModelScope.launch {
                        preferencesRepository.setUserName(trimmed)
                        _uiState.update {
                            it.copy(
                                isEditingName = false,
                                userMessage = "Name updated"
                            )
                        }
                    }
                }
            }

            is SettingsUiEvent.OnSelectTerminology -> {
                viewModelScope.launch {
                    preferencesRepository.setPreferredTerminology(event.terminology)
                    _uiState.update {
                        it.copy(
                            terminology = event.terminology,
                            userMessage = "Terminology updated to ${event.terminology.pluralTitle}"
                        )
                    }
                }
            }

            SettingsUiEvent.OnOpenAddTagDialog -> {
                _uiState.update { it.copy(isAddTagDialogOpen = true) }
            }

            SettingsUiEvent.OnCloseTagDialogs -> {
                _uiState.update {
                    it.copy(
                        isAddTagDialogOpen = false,
                        editingTag = null,
                        mergingSourceTag = null
                    )
                }
            }

            is SettingsUiEvent.OnCreateTag -> {
                val created = contactRepository.addTag(event.name, event.colorHex)
                _uiState.update {
                    it.copy(
                        isAddTagDialogOpen = false,
                        userMessage = "Tag \"${created.name}\" created"
                    )
                }
            }

            is SettingsUiEvent.OnOpenEditTagDialog -> {
                _uiState.update { it.copy(editingTag = event.tag) }
            }

            is SettingsUiEvent.OnUpdateTag -> {
                contactRepository.updateTag(event.tag)
                _uiState.update {
                    it.copy(
                        editingTag = null,
                        userMessage = "Tag \"${event.tag.name}\" updated"
                    )
                }
            }

            is SettingsUiEvent.OnOpenMergeTagDialog -> {
                _uiState.update { it.copy(mergingSourceTag = event.sourceTag) }
            }

            is SettingsUiEvent.OnConfirmMergeTag -> {
                val source = _uiState.value.tags.firstOrNull { it.id == event.sourceTagId }
                val target = _uiState.value.tags.firstOrNull { it.id == event.targetTagId }
                contactRepository.mergeTags(event.sourceTagId, event.targetTagId)
                _uiState.update {
                    it.copy(
                        mergingSourceTag = null,
                        userMessage = "Merged \"${source?.name ?: "source"}\" into \"${target?.name ?: "target"}\""
                    )
                }
            }

            is SettingsUiEvent.OnDeleteTag -> {
                val tag = _uiState.value.tags.firstOrNull { it.id == event.tagId }
                contactRepository.deleteTag(event.tagId)
                _uiState.update {
                    it.copy(
                        editingTag = null,
                        userMessage = "Deleted tag \"${tag?.name ?: "tag"}\""
                    )
                }
            }

            SettingsUiEvent.OnUndoDeleteTag -> {
                if (contactRepository.undoLastDeleteTag()) {
                    _uiState.update { it.copy(userMessage = "Tag restored") }
                }
            }

            is SettingsUiEvent.OnStartExportBundle -> {
                if (workManager != null) {
                    val request = OneTimeWorkRequestBuilder<ExportDataWorker>()
                        .addTag(ExportDataWorker.WORK_TAG_EXPORT)
                        .setInputData(
                            workDataOf(ExportDataWorker.KEY_OUTPUT_URI to (event.outputUri ?: ""))
                        )
                        .build()
                    workManager.enqueue(request)
                    _uiState.update {
                        it.copy(userMessage = "Assembling Export Bundle via WorkManager...")
                    }
                } else {
                    _uiState.update {
                        it.copy(userMessage = "Export Bundle scheduled")
                    }
                }
            }

            SettingsUiEvent.OnExportBackupJson -> {
                viewModelScope.launch {
                    val snapshot = contactRepository.buildBackupSnapshot()
                    val payload = BackupSnapshotCodec.encode(snapshot)
                    _uiState.update {
                        it.copy(
                            userMessage = "Prepared Backup Snapshot (${snapshot.contacts.size} records)",
                            exportSharePayload = payload
                        )
                    }
                }
            }

            is SettingsUiEvent.OnSaveBackupSnapshotToUri -> {
                val io = backupUriIo ?: return
                viewModelScope.launch {
                    runCatching {
                        val snapshot = contactRepository.buildBackupSnapshot()
                        val payload = BackupSnapshotCodec.encode(snapshot)
                        io.writeText(event.outputUri, payload)
                        snapshot.contacts.size
                    }.onSuccess { count ->
                        _uiState.update {
                            it.copy(userMessage = "Backup Snapshot saved ($count contacts)")
                        }
                    }.onFailure { err ->
                        _uiState.update {
                            it.copy(userMessage = err.message ?: "Failed to save Backup Snapshot")
                        }
                    }
                }
            }

            is SettingsUiEvent.OnRestoreBackupFromUri -> {
                val io = backupUriIo ?: return
                viewModelScope.launch {
                    runCatching {
                        val json = io.readText(event.inputUri)
                        BackupSnapshotCodec.decode(json)
                    }.onSuccess { snapshot ->
                        _uiState.update { it.copy(pendingRestoreSnapshot = snapshot) }
                    }.onFailure { err ->
                        _uiState.update {
                            it.copy(userMessage = err.message ?: "Could not read Backup Snapshot")
                        }
                    }
                }
            }

            is SettingsUiEvent.OnPrepareRestoreBackup -> {
                val parsed = runCatching { BackupSnapshotCodec.decode(event.json) }
                parsed.onSuccess { snapshot ->
                    _uiState.update { it.copy(pendingRestoreSnapshot = snapshot) }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(userMessage = err.message ?: "Invalid Backup Snapshot file")
                    }
                }
            }

            SettingsUiEvent.OnDismissRestoreDialog -> {
                _uiState.update { it.copy(pendingRestoreSnapshot = null) }
            }

            is SettingsUiEvent.OnConfirmRestoreBackup -> {
                val snapshot = _uiState.value.pendingRestoreSnapshot ?: return
                viewModelScope.launch {
                    _uiState.update { it.copy(isRestoring = true, pendingRestoreSnapshot = null) }
                    runCatching {
                        contactRepository.restoreBackupSnapshot(snapshot, event.mode)
                        preferencesRepository.setHasSeededSampleData(true)
                    }.onSuccess {
                        val verb = if (event.mode == RestoreMode.MERGE) "Merged" else "Restored"
                        _uiState.update {
                            it.copy(
                                isRestoring = false,
                                userMessage = "$verb ${snapshot.contacts.size} contacts from Backup Snapshot"
                            )
                        }
                    }.onFailure { err ->
                        _uiState.update {
                            it.copy(
                                isRestoring = false,
                                userMessage = err.message ?: "Failed to restore Backup Snapshot"
                            )
                        }
                    }
                }
            }

            SettingsUiEvent.OnClearSampleData -> {
                viewModelScope.launch {
                    val removed = contactRepository.clearSampleData()
                    preferencesRepository.setHasSeededSampleData(true)
                    _uiState.update {
                        it.copy(
                            userMessage = if (removed > 0) {
                                "Cleared $removed sample contacts"
                            } else {
                                "No sample contacts to clear"
                            }
                        )
                    }
                }
            }

            SettingsUiEvent.OnDeleteAllData -> {
                viewModelScope.launch {
                    contactRepository.deleteAllData()
                    preferencesRepository.setHasSeededSampleData(true)
                    _uiState.update {
                        it.copy(userMessage = "All contacts and history deleted")
                    }
                }
            }

            SettingsUiEvent.OnDismissUserMessage -> {
                _uiState.update { it.copy(userMessage = null) }
            }

            SettingsUiEvent.OnClearExportPayload -> {
                _uiState.update { it.copy(exportSharePayload = null) }
            }

            is SettingsUiEvent.OnSelectThemeMode -> {
                viewModelScope.launch {
                    preferencesRepository.setThemeMode(event.themeMode)
                }
            }

            is SettingsUiEvent.OnSelectThemeStyle -> {
                viewModelScope.launch {
                    preferencesRepository.setThemeStyle(event.themeStyle)
                    _uiState.update {
                        it.copy(
                            themeStyle = event.themeStyle,
                            userMessage = "Design theme updated to ${event.themeStyle.title}"
                        )
                    }
                }
            }

            is SettingsUiEvent.OnSelectFirstDayOfWeek -> {
                viewModelScope.launch {
                    preferencesRepository.setFirstDayOfWeek(event.firstDayOfWeek)
                    _uiState.update {
                        it.copy(
                            firstDayOfWeek = event.firstDayOfWeek,
                            userMessage = "Week start set to ${event.firstDayOfWeek.title}"
                        )
                    }
                }
            }

            is SettingsUiEvent.OnToggleDynamicColor -> {
                viewModelScope.launch {
                    preferencesRepository.setDynamicColor(event.enabled)
                }
            }

            is SettingsUiEvent.OnToggleReduceAnimations -> {
                viewModelScope.launch {
                    preferencesRepository.setReduceAnimations(event.enabled)
                    _uiState.update {
                        it.copy(
                            userMessage = if (event.enabled) "Reduced animations enabled" else "Standard animations enabled"
                        )
                    }
                }
            }

            is SettingsUiEvent.OnSetNotificationTime -> {
                viewModelScope.launch {
                    preferencesRepository.setNotificationTime(event.hour, event.minute)
                    contactRepository.rescheduleDateOnlyFollowUps(event.hour, event.minute)
                    val digestFreq = _uiState.value.checkInDigestFrequency
                    if (workManager != null && digestFreq != CheckInDigestFrequency.OFF) {
                        CheckInDigestScheduler.syncSchedule(
                            workManager = workManager,
                            frequency = digestFreq,
                            preferredHour = event.hour,
                            preferredMinute = event.minute,
                            preferredDayOfWeek = _uiState.value.checkInDigestWeekday
                        )
                    }
                    _uiState.update {
                        it.copy(userMessage = "Reminder delivery time updated")
                    }
                }
            }

            is SettingsUiEvent.OnSelectDefaultSnoozeDays -> {
                val safeDays = if (event.days in listOf(1, 3, 7)) event.days else 3
                contactRepository.setDefaultSnoozeDays(safeDays)
                viewModelScope.launch {
                    preferencesRepository.setDefaultSnoozeDays(safeDays)
                    _uiState.update {
                        it.copy(
                            defaultSnoozeDays = safeDays,
                            userMessage = "Default snooze set to ${safeDays}d"
                        )
                    }
                }
            }

            is SettingsUiEvent.OnSelectCheckInDigestFrequency -> {
                viewModelScope.launch {
                    preferencesRepository.setCheckInDigestFrequency(event.frequency)
                    val state = _uiState.value
                    if (workManager != null) {
                        CheckInDigestScheduler.syncSchedule(
                            workManager = workManager,
                            frequency = event.frequency,
                            preferredHour = state.notificationHour,
                            preferredMinute = state.notificationMinute,
                            preferredDayOfWeek = state.checkInDigestWeekday
                        )
                    }
                    _uiState.update {
                        it.copy(
                            checkInDigestFrequency = event.frequency,
                            userMessage = when (event.frequency) {
                                CheckInDigestFrequency.OFF -> "Check-in digest turned off"
                                CheckInDigestFrequency.WEEKLY -> "Weekly check-in digest enabled"
                                CheckInDigestFrequency.BIWEEKLY -> "Biweekly check-in digest enabled"
                            }
                        )
                    }
                }
            }

            is SettingsUiEvent.OnSelectCheckInDigestWeekday -> {
                viewModelScope.launch {
                    preferencesRepository.setCheckInDigestWeekday(event.weekday)
                    val state = _uiState.value
                    if (workManager != null && state.checkInDigestFrequency != CheckInDigestFrequency.OFF) {
                        CheckInDigestScheduler.syncSchedule(
                            workManager = workManager,
                            frequency = state.checkInDigestFrequency,
                            preferredHour = state.notificationHour,
                            preferredMinute = state.notificationMinute,
                            preferredDayOfWeek = event.weekday
                        )
                    }
                    _uiState.update {
                        it.copy(
                            checkInDigestWeekday = event.weekday,
                            userMessage = "Check-in digest day set"
                        )
                    }
                }
            }

            is SettingsUiEvent.OnToggleSerendipityPrompts -> {
                contactRepository.setSerendipityPromptsEnabled(event.enabled)
                viewModelScope.launch {
                    preferencesRepository.setSerendipityPromptsEnabled(event.enabled)
                    _uiState.update {
                        it.copy(
                            serendipityPromptsEnabled = event.enabled,
                            userMessage = if (event.enabled) "Serendipity prompts enabled" else "Serendipity prompts hidden"
                        )
                    }
                }
            }

            is SettingsUiEvent.OnToggleHaptics -> {
                viewModelScope.launch {
                    preferencesRepository.setHapticsEnabled(event.enabled)
                    _uiState.update {
                        it.copy(
                            hapticsEnabled = event.enabled,
                            userMessage = if (event.enabled) "Tactile feedback enabled" else "Tactile feedback muted"
                        )
                    }
                }
            }

            // Capture Flows Handlers (ADR-0012)
            is SettingsUiEvent.OnSelectActiveFlowPreset -> {
                viewModelScope.launch {
                    preferencesRepository.setActiveFlowPresetId(event.presetId)
                    _uiState.update {
                        val name = it.flowPresets.firstOrNull { p -> p.id == event.presetId }?.name ?: "Flow"
                        it.copy(
                            activeFlowPresetId = event.presetId,
                            selectedEditingPresetId = event.presetId,
                            userMessage = "Active flow set to $name"
                        )
                    }
                }
            }

            is SettingsUiEvent.OnSelectPresetToEdit -> {
                _uiState.update { it.copy(selectedEditingPresetId = event.presetId) }
            }

            is SettingsUiEvent.OnMoveComponentUp -> {
                val preset = _uiState.value.flowPresets.firstOrNull { it.id == event.presetId } ?: return
                val components = preset.components.toMutableList()
                val index = components.indexOfFirst { it.id == event.componentId }
                if (index > 0) {
                    val item = components.removeAt(index)
                    components.add(index - 1, item)
                    val reindexed = components.mapIndexed { idx, comp -> comp.copy(stepOrder = idx) }
                    viewModelScope.launch {
                        captureFlowRepository.updatePresetComponents(event.presetId, reindexed)
                    }
                }
            }

            is SettingsUiEvent.OnMoveComponentDown -> {
                val preset = _uiState.value.flowPresets.firstOrNull { it.id == event.presetId } ?: return
                val components = preset.components.toMutableList()
                val index = components.indexOfFirst { it.id == event.componentId }
                if (index >= 0 && index < components.size - 1) {
                    val item = components.removeAt(index)
                    components.add(index + 1, item)
                    val reindexed = components.mapIndexed { idx, comp -> comp.copy(stepOrder = idx) }
                    viewModelScope.launch {
                        captureFlowRepository.updatePresetComponents(event.presetId, reindexed)
                    }
                }
            }

            is SettingsUiEvent.OnToggleComponentEnabled -> {
                val preset = _uiState.value.flowPresets.firstOrNull { it.id == event.presetId } ?: return
                val updated = preset.components.map { comp ->
                    if (comp.id == event.componentId) comp.copy(isEnabled = event.isEnabled) else comp
                }
                viewModelScope.launch {
                    captureFlowRepository.updatePresetComponents(event.presetId, updated)
                }
            }

            is SettingsUiEvent.OnResetPresetToDefault -> {
                viewModelScope.launch {
                    captureFlowRepository.resetPresetToDefault(event.presetId)
                    _uiState.update { it.copy(userMessage = "Reset preset components to default") }
                }
            }

            is SettingsUiEvent.OnDeleteCustomPreset -> {
                viewModelScope.launch {
                    captureFlowRepository.deleteCustomPreset(event.presetId)
                    val wasActive = _uiState.value.activeFlowPresetId == event.presetId
                    if (wasActive) {
                        preferencesRepository.setActiveFlowPresetId(FlowPreset.PRESET_DEFAULT)
                    }
                    _uiState.update {
                        val nextActive = if (it.activeFlowPresetId == event.presetId) FlowPreset.PRESET_DEFAULT else it.activeFlowPresetId
                        it.copy(
                            activeFlowPresetId = nextActive,
                            selectedEditingPresetId = nextActive,
                            userMessage = "Custom flow preset deleted"
                        )
                    }
                }
            }

            SettingsUiEvent.OnOpenCreatePresetDialog -> {
                _uiState.update { it.copy(isCreatePresetDialogOpen = true) }
            }

            SettingsUiEvent.OnCloseCreatePresetDialog -> {
                _uiState.update { it.copy(isCreatePresetDialogOpen = false) }
            }

            is SettingsUiEvent.OnCreateCustomPreset -> {
                viewModelScope.launch {
                    val defaultPreset = FlowPreset.createDefaultPresets().first()
                    val newPreset = captureFlowRepository.createCustomPreset(
                        name = event.name.trim().ifEmpty { "Custom Flow" },
                        description = event.description.trim().ifEmpty { "Custom Capture Flow" },
                        components = defaultPreset.components.map { it.copy(id = UUID.randomUUID().toString()) }
                    )
                    preferencesRepository.setActiveFlowPresetId(newPreset.id)
                    _uiState.update {
                        it.copy(
                            isCreatePresetDialogOpen = false,
                            activeFlowPresetId = newPreset.id,
                            selectedEditingPresetId = newPreset.id,
                            userMessage = "Created '${newPreset.name}' flow preset"
                        )
                    }
                }
            }

            is SettingsUiEvent.OnAddComponentToPreset -> {
                val preset = _uiState.value.flowPresets.firstOrNull { it.id == event.presetId } ?: return
                val newComp = CaptureComponent(
                    type = event.type,
                    label = event.label.ifBlank { event.type.defaultLabel },
                    stepOrder = preset.components.size,
                    isRequired = event.type.isSystemMandatory
                )
                val updated = preset.components + newComp
                viewModelScope.launch {
                    captureFlowRepository.updatePresetComponents(event.presetId, updated)
                }
            }
        }
    }
}
