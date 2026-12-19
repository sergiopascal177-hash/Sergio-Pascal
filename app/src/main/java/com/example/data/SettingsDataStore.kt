package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "commanda_bot_settings")

class SettingsDataStore(private val context: Context) {

    companion object {
        val KEY_MAX_ACTIONS = intPreferencesKey("max_action_limit")
        val KEY_SCROLL_SPEED = intPreferencesKey("scroll_speed_preset")
        val KEY_SCROLL_DISTANCE = intPreferencesKey("scroll_distance_px")
        val KEY_MIN_PAUSE = floatPreferencesKey("min_pause_seconds")
        val KEY_MAX_PAUSE = floatPreferencesKey("max_pause_seconds")
        val KEY_FLOATING_WIDGET = booleanPreferencesKey("floating_widget_enabled")
        val KEY_HAPTIC = booleanPreferencesKey("haptic_feedback")
        val KEY_CONFIRM_LIKE = booleanPreferencesKey("confirm_before_like")
        val KEY_SCROLL_DIRECTION = stringPreferencesKey("scroll_direction")
    }

    val settingsFlow: Flow<BotSettings> = context.dataStore.data.map { preferences ->
        val maxActions = preferences[KEY_MAX_ACTIONS] ?: 100
        val scrollSpeed = preferences[KEY_SCROLL_SPEED] ?: 3
        val scrollDistance = preferences[KEY_SCROLL_DISTANCE] ?: 600
        val minPause = preferences[KEY_MIN_PAUSE] ?: 1.5f
        val maxPause = preferences[KEY_MAX_PAUSE] ?: 4.0f
        val floatingWidget = preferences[KEY_FLOATING_WIDGET] ?: true
        val haptic = preferences[KEY_HAPTIC] ?: true
        val confirmLike = preferences[KEY_CONFIRM_LIKE] ?: true
        val directionStr = preferences[KEY_SCROLL_DIRECTION] ?: ScrollDirection.DOWN.name
        val direction = try {
            ScrollDirection.valueOf(directionStr)
        } catch (e: Exception) {
            ScrollDirection.DOWN
        }

        BotSettings(
            maxActionLimit = maxActions,
            scrollSpeedPreset = scrollSpeed,
            scrollDistancePx = scrollDistance,
            minPauseSeconds = minPause,
            maxPauseSeconds = maxPause,
            floatingWidgetEnabled = floatingWidget,
            hapticFeedbackEnabled = haptic,
            confirmBeforeLike = confirmLike,
            scrollDirection = direction
        )
    }

    suspend fun updateSettings(settings: BotSettings) {
        context.dataStore.edit { preferences ->
            preferences[KEY_MAX_ACTIONS] = settings.maxActionLimit
            preferences[KEY_SCROLL_SPEED] = settings.scrollSpeedPreset
            preferences[KEY_SCROLL_DISTANCE] = settings.scrollDistancePx
            preferences[KEY_MIN_PAUSE] = settings.minPauseSeconds
            preferences[KEY_MAX_PAUSE] = settings.maxPauseSeconds
            preferences[KEY_FLOATING_WIDGET] = settings.floatingWidgetEnabled
            preferences[KEY_HAPTIC] = settings.hapticFeedbackEnabled
            preferences[KEY_CONFIRM_LIKE] = settings.confirmBeforeLike
            preferences[KEY_SCROLL_DIRECTION] = settings.scrollDirection.name
        }
    }

    suspend fun resetToDefaults() {
        context.dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}
