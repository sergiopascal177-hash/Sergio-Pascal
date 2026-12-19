package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.util.DisplayMetrics
import android.view.accessibility.AccessibilityEvent
import com.example.data.BotManager
import com.example.data.BotState
import com.example.data.LogLevel
import com.example.data.ScrollDirection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

class CommandaAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(Dispatchers.Main)
    private var automationJob: Job? = null

    companion object {
        var instance: CommandaAccessibilityService? = null
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        BotManager.setAccessibilityConnected(true)
        observeBotState()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Optional window change inspection
    }

    override fun onInterrupt() {
        BotManager.addLog("Accessibility service interrupted", LogLevel.WARNING)
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        automationJob?.cancel()
        serviceScope.cancel()
        BotManager.setAccessibilityConnected(false)
    }

    private fun observeBotState() {
        serviceScope.launch {
            BotManager.botState.collect { state ->
                when (state) {
                    BotState.RUNNING -> startAutomationLoop()
                    BotState.PAUSED, BotState.STOPPED -> stopAutomationLoop()
                }
            }
        }
    }

    private fun startAutomationLoop() {
        if (automationJob?.isActive == true) return

        automationJob = serviceScope.launch {
            BotManager.addLog("Auto-scroll engine active", LogLevel.INFO)
            while (isActive && BotManager.botState.value == BotState.RUNNING) {
                val settings = BotManager.getSettings()

                // Perform smooth scroll gesture
                performScrollGesture(settings.scrollDirection, settings.scrollSpeedPreset)

                // Compute natural randomized pause between min and max
                val minPauseMs = (settings.minPauseSeconds * 1000).toLong().coerceAtLeast(500L)
                val maxPauseMs = (settings.maxPauseSeconds * 1000).toLong().coerceAtLeast(minPauseMs)
                val pauseMs = if (maxPauseMs > minPauseMs) {
                    Random.nextLong(minPauseMs, maxPauseMs + 1)
                } else {
                    minPauseMs
                }

                delay(pauseMs)
            }
        }
    }

    private fun stopAutomationLoop() {
        automationJob?.cancel()
        automationJob = null
    }

    private fun performScrollGesture(direction: ScrollDirection, speedPreset: Int) {
        val displayMetrics: DisplayMetrics = resources.displayMetrics
        val width = displayMetrics.widthPixels.toFloat().coerceAtLeast(400f)
        val height = displayMetrics.heightPixels.toFloat().coerceAtLeast(800f)

        val startX = width * 0.5f
        val endX = width * 0.5f

        val startY: Float
        val endY: Float

        if (direction == ScrollDirection.DOWN) {
            // Swipe from bottom toward top to scroll content downwards
            startY = height * 0.75f
            endY = height * 0.28f
        } else {
            // Swipe from top toward bottom to scroll content upwards
            startY = height * 0.28f
            endY = height * 0.75f
        }

        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }

        // Speed preset maps to stroke duration (faster preset = shorter swipe stroke)
        val strokeDuration = when (speedPreset) {
            1 -> 750L // slow & gentle
            2 -> 550L
            3 -> 400L // balanced
            4 -> 280L
            5 -> 180L // swift
            else -> 400L
        }

        val gestureDescription = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, strokeDuration))
            .build()

        dispatchGesture(gestureDescription, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                super.onCompleted(gestureDescription)
                BotManager.recordScroll(this@CommandaAccessibilityService)
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                super.onCancelled(gestureDescription)
                BotManager.addLog("Scroll gesture interrupted or cancelled", LogLevel.WARNING)
            }
        }, null)
    }
}
