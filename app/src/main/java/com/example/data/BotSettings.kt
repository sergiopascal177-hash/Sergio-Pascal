package com.example.data

enum class ScrollDirection {
    DOWN,
    UP
}

data class BotSettings(
    val maxActionLimit: Int = 100, // 0 means unlimited
    val scrollSpeedPreset: Int = 3, // 1 to 5 (3 = balanced)
    val scrollDistancePx: Int = 600, // scroll swipe distance
    val minPauseSeconds: Float = 1.5f,
    val maxPauseSeconds: Float = 4.0f,
    val floatingWidgetEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val confirmBeforeLike: Boolean = true,
    val scrollDirection: ScrollDirection = ScrollDirection.DOWN
)
