package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BotManager
import com.example.data.BotSettings
import com.example.data.BotState
import com.example.data.LogLevel
import com.example.data.SettingsDataStore
import com.example.service.FloatingWidgetService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BotViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsDataStore = SettingsDataStore(application)

    val settings: StateFlow<BotSettings> = settingsDataStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = BotSettings()
    )

    val botState: StateFlow<BotState> = BotManager.botState
    val totalActions: StateFlow<Int> = BotManager.totalActions
    val scrollCount: StateFlow<Int> = BotManager.scrollCount
    val likesCount: StateFlow<Int> = BotManager.likesCount
    val sessionDurationSeconds: StateFlow<Long> = BotManager.sessionDurationSeconds
    val logs = BotManager.logs
    val isAccessibilityConnected = BotManager.isAccessibilityConnected
    val isOverlayGranted = BotManager.isOverlayGranted
    val pendingLikeDialog = BotManager.pendingLikeDialog

    private val _isFloatingWidgetRunning = MutableStateFlow(FloatingWidgetService.isRunning)
    val isFloatingWidgetRunning: StateFlow<Boolean> = _isFloatingWidgetRunning.asStateFlow()

    init {
        // Sync active settings to BotManager
        viewModelScope.launch {
            settings.collect { currentSettings ->
                BotManager.updateSettings(currentSettings)
            }
        }
    }

    fun refreshPermissions(context: Context) {
        val overlay = Settings.canDrawOverlays(context)
        BotManager.setOverlayGranted(overlay)
        _isFloatingWidgetRunning.value = FloatingWidgetService.isRunning
    }

    fun startBot() {
        BotManager.startBot(getApplication())
    }

    fun pauseBot() {
        BotManager.pauseBot(getApplication())
    }

    fun resumeBot() {
        BotManager.resumeBot(getApplication())
    }

    fun stopBot() {
        BotManager.stopBot(getApplication())
    }

    fun resetCounters() {
        BotManager.resetCounters()
    }

    fun updateSettings(newSettings: BotSettings) {
        viewModelScope.launch {
            settingsDataStore.updateSettings(newSettings)
            BotManager.updateSettings(newSettings)
            BotManager.addLog("Settings updated", LogLevel.INFO)
        }
    }

    fun resetSettings() {
        viewModelScope.launch {
            settingsDataStore.resetToDefaults()
            BotManager.updateSettings(BotSettings())
            BotManager.addLog("Settings reset to defaults", LogLevel.INFO)
        }
    }

    fun toggleFloatingWidget(enable: Boolean) {
        val context = getApplication<Application>()
        if (enable) {
            if (Settings.canDrawOverlays(context)) {
                FloatingWidgetService.start(context)
                _isFloatingWidgetRunning.value = true
            } else {
                BotManager.addLog("Cannot start floating widget: Overlay permission required", LogLevel.WARNING)
            }
        } else {
            FloatingWidgetService.stop(context)
            _isFloatingWidgetRunning.value = false
        }
    }

    fun confirmPendingLike() {
        BotManager.confirmPendingLike(getApplication())
    }

    fun cancelPendingLike() {
        BotManager.cancelPendingLike()
    }

    fun recordManualLike() {
        if (settings.value.confirmBeforeLike) {
            BotManager.requestLikeConfirmation()
        } else {
            BotManager.recordLike(getApplication())
        }
    }

    fun recordManualScroll() {
        BotManager.recordScroll(getApplication())
    }

    fun clearLogs() {
        BotManager.clearLogs()
    }
}
