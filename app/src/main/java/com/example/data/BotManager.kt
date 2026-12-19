package com.example.data

import android.content.Context
import android.os.Build
import android.os.CombinedVibration
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

object BotManager {

    private val scope = CoroutineScope(Dispatchers.Default)
    private var timerJob: Job? = null

    private val _botState = MutableStateFlow(BotState.STOPPED)
    val botState: StateFlow<BotState> = _botState.asStateFlow()

    private val _totalActions = MutableStateFlow(0)
    val totalActions: StateFlow<Int> = _totalActions.asStateFlow()

    private val _scrollCount = MutableStateFlow(0)
    val scrollCount: StateFlow<Int> = _scrollCount.asStateFlow()

    private val _likesCount = MutableStateFlow(0)
    val likesCount: StateFlow<Int> = _likesCount.asStateFlow()

    private val _sessionDurationSeconds = MutableStateFlow(0L)
    val sessionDurationSeconds: StateFlow<Long> = _sessionDurationSeconds.asStateFlow()

    private val _logs = MutableStateFlow<List<BotLog>>(emptyList())
    val logs: StateFlow<List<BotLog>> = _logs.asStateFlow()

    private val _isAccessibilityConnected = MutableStateFlow(false)
    val isAccessibilityConnected: StateFlow<Boolean> = _isAccessibilityConnected.asStateFlow()

    private val _isOverlayGranted = MutableStateFlow(false)
    val isOverlayGranted: StateFlow<Boolean> = _isOverlayGranted.asStateFlow()

    private val _pendingLikeDialog = MutableStateFlow(false)
    val pendingLikeDialog: StateFlow<Boolean> = _pendingLikeDialog.asStateFlow()

    private var activeSettings = BotSettings()

    fun updateSettings(settings: BotSettings) {
        activeSettings = settings
    }

    fun getSettings(): BotSettings = activeSettings

    fun setAccessibilityConnected(connected: Boolean) {
        _isAccessibilityConnected.value = connected
        if (connected) {
            addLog("Accessibility service connected & ready", LogLevel.SUCCESS)
        } else {
            addLog("Accessibility service disconnected", LogLevel.WARNING)
        }
    }

    fun setOverlayGranted(granted: Boolean) {
        _isOverlayGranted.value = granted
    }

    fun startBot(context: Context? = null) {
        if (_botState.value == BotState.RUNNING) return
        _botState.value = BotState.RUNNING
        startTimer()
        context?.let { triggerHaptic(it, 100) }
        addLog("COMMANDA BOT started", LogLevel.ACTION)
    }

    fun pauseBot(context: Context? = null) {
        if (_botState.value != BotState.RUNNING) return
        _botState.value = BotState.PAUSED
        pauseTimer()
        context?.let { triggerHaptic(it, 50) }
        addLog("COMMANDA BOT paused", LogLevel.INFO)
    }

    fun resumeBot(context: Context? = null) {
        if (_botState.value != BotState.PAUSED) return
        _botState.value = BotState.RUNNING
        startTimer()
        context?.let { triggerHaptic(it, 75) }
        addLog("COMMANDA BOT resumed", LogLevel.ACTION)
    }

    fun stopBot(context: Context? = null) {
        if (_botState.value == BotState.STOPPED) return
        _botState.value = BotState.STOPPED
        stopTimer()
        context?.let { triggerHaptic(it, 150) }
        addLog("COMMANDA BOT stopped", LogLevel.WARNING)
    }

    fun toggleStartStop(context: Context? = null) {
        if (_botState.value == BotState.STOPPED) {
            startBot(context)
        } else {
            stopBot(context)
        }
    }

    fun togglePauseResume(context: Context? = null) {
        if (_botState.value == BotState.RUNNING) {
            pauseBot(context)
        } else if (_botState.value == BotState.PAUSED) {
            resumeBot(context)
        }
    }

    fun recordScroll(context: Context? = null) {
        if (_botState.value != BotState.RUNNING) return
        _scrollCount.value += 1
        _totalActions.value += 1
        addLog("Auto-scroll performed (#${_scrollCount.value})", LogLevel.ACTION)

        checkLimit(context)
    }

    fun recordLike(context: Context? = null) {
        _likesCount.value += 1
        _totalActions.value += 1
        addLog("Action confirmed & recorded (#${_likesCount.value})", LogLevel.SUCCESS)
        checkLimit(context)
    }

    fun requestLikeConfirmation() {
        _pendingLikeDialog.value = true
        addLog("Pending user confirmation for like action...", LogLevel.INFO)
    }

    fun confirmPendingLike(context: Context? = null) {
        _pendingLikeDialog.value = false
        recordLike(context)
    }

    fun cancelPendingLike() {
        _pendingLikeDialog.value = false
        addLog("Like action skipped by user", LogLevel.INFO)
    }

    private fun checkLimit(context: Context?) {
        val limit = activeSettings.maxActionLimit
        if (limit > 0 && _totalActions.value >= limit) {
            addLog("Reached maximum action limit ($limit). Stopping bot automatically.", LogLevel.SUCCESS)
            stopBot(context)
        }
    }

    fun resetCounters() {
        _totalActions.value = 0
        _scrollCount.value = 0
        _likesCount.value = 0
        _sessionDurationSeconds.value = 0L
        addLog("Action counters reset to zero", LogLevel.INFO)
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }

    fun addLog(message: String, level: LogLevel = LogLevel.INFO) {
        val newLog = BotLog(message = message, level = level)
        val current = _logs.value.toMutableList()
        current.add(0, newLog)
        if (current.size > 150) {
            _logs.value = current.take(150)
        } else {
            _logs.value = current
        }
    }

    private fun startTimer() {
        if (timerJob?.isActive == true) return
        timerJob = scope.launch {
            while (isActive && _botState.value == BotState.RUNNING) {
                delay(1000)
                _sessionDurationSeconds.value += 1
            }
        }
    }

    private fun pauseTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    fun triggerHaptic(context: Context, durationMs: Long) {
        if (!activeSettings.hapticFeedbackEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(durationMs)
                }
            }
        } catch (_: Exception) {
        }
    }
}
