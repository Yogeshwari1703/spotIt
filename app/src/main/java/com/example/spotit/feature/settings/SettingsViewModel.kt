package com.example.spotit.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.spotit.core.common.Resource
import com.example.spotit.core.utils.DataExportManager
import com.example.spotit.core.utils.LocaleManager
import com.example.spotit.data.local.preferences.UserPreferencesDataStore
import com.example.spotit.domain.model.ThemePreference
import com.example.spotit.domain.model.UserPreferences
import com.example.spotit.domain.repository.ItemRepository
import com.example.spotit.domain.repository.SyncRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val prefs: UserPreferences = UserPreferences(),
    val pendingSyncCount: Int = 0,
    val isSyncing: Boolean = false,
    val isExporting: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesDataStore: UserPreferencesDataStore,
    private val itemRepository: ItemRepository,
    private val syncRepository: SyncRepository,
    private val dataExportManager: DataExportManager
) : ViewModel() {

    private val isSyncing = MutableStateFlow(false)
    private val isExporting = MutableStateFlow(false)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesDataStore.preferencesFlow,
        itemRepository.observePendingSyncCount(),
        isSyncing,
        isExporting
    ) { prefs, pending, syncing, exporting ->
        SettingsUiState(
            prefs = prefs,
            pendingSyncCount = pending,
            isSyncing = syncing,
            isExporting = exporting
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun setLanguage(code: String) {
        viewModelScope.launch {
            preferencesDataStore.setLanguageCode(code)
            LocaleManager.applyLanguage(code)
        }
    }

    fun setTheme(theme: ThemePreference) {
        viewModelScope.launch { preferencesDataStore.setThemePreference(theme) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesDataStore.setNotificationsEnabled(enabled) }
    }

    fun setSyncEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesDataStore.setSyncEnabled(enabled) }
    }

    fun setServerUrl(url: String) {
        viewModelScope.launch {
            preferencesDataStore.setServerBaseUrl(url)
            _message.value = "Server URL updated"
        }
    }

    fun setAuthToken(token: String) {
        viewModelScope.launch {
            preferencesDataStore.setAuthToken(token.trim())
            _message.value = "API token updated"
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            isSyncing.value = true
            when (val res = syncRepository.syncPendingChanges()) {
                is Resource.Success -> _message.value = res.data.message
                is Resource.Error -> _message.value = res.message
                is Resource.Loading -> Unit
            }
            isSyncing.value = false
        }
    }

    fun exportData() {
        viewModelScope.launch {
            isExporting.value = true
            dataExportManager.exportToJsonAndShare()
                .onSuccess { _message.value = "Backup file ready to share." }
                .onFailure { _message.value = "Failed to export data." }
            isExporting.value = false
        }
    }

    fun deleteAllData() {
        viewModelScope.launch {
            itemRepository.deleteAllData()
            _message.value = "All local data has been cleared."
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
