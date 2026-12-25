package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ishoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "ishora_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val CURSOR_SENSITIVITY = floatPreferencesKey("cursor_sensitivity")
        val SMOOTHING_FACTOR = floatPreferencesKey("smoothing_factor")
        val PREVIEW_SCALE = floatPreferencesKey("preview_scale")
        val CURSOR_SIZE_DP = floatPreferencesKey("cursor_size_dp")
        val SHOW_HANDS_ON_SCREEN = booleanPreferencesKey("show_hands_on_screen")
        val AUTO_MINIMIZE = booleanPreferencesKey("auto_minimize")
        val BLINK_SENSITIVITY = floatPreferencesKey("blink_sensitivity")
        val DOUBLE_BLINK_WINDOW = intPreferencesKey("double_blink_window")
        val EYE_GAIN_X = floatPreferencesKey("eye_gain_x")
        val EYE_GAIN_Y = floatPreferencesKey("eye_gain_y")
        val EYE_OFFSET_X = floatPreferencesKey("eye_offset_x")
        val EYE_OFFSET_Y = floatPreferencesKey("eye_offset_y")
        val HEAD_DEAD_ZONE = floatPreferencesKey("head_dead_zone")
        val HEAD_TURN_TRIGGER = floatPreferencesKey("head_turn_trigger")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val IGNORE_HAND_OVER_FACE = booleanPreferencesKey("ignore_hand_over_face")
        val LOCK_EYE_DURING_HEAD_MOVE = booleanPreferencesKey("lock_eye_during_head_move")
        val SUPPRESS_HEAD_WHEN_HAND = booleanPreferencesKey("suppress_head_when_hand")
        val ANTI_JUMP_MAX_STEP = floatPreferencesKey("anti_jump_max_step")
    }

    val settingsFlow: Flow<UserSettings> = context.ishoraDataStore.data.map { prefs ->
        readSettings(prefs)
    }

    private fun readSettings(prefs: Preferences): UserSettings = UserSettings(
        cursorSensitivity = prefs[Keys.CURSOR_SENSITIVITY] ?: 1.35f,
        smoothingFactor = prefs[Keys.SMOOTHING_FACTOR] ?: 0.28f,
        previewScale = prefs[Keys.PREVIEW_SCALE] ?: 1.0f,
        cursorSizeDp = prefs[Keys.CURSOR_SIZE_DP] ?: 26f,
        showHandsOnScreen = prefs[Keys.SHOW_HANDS_ON_SCREEN] ?: true,
        autoMinimizeOnReady = prefs[Keys.AUTO_MINIMIZE] ?: true,
        blinkSensitivity = prefs[Keys.BLINK_SENSITIVITY] ?: 0.48f,
        doubleBlinkWindowMs = prefs[Keys.DOUBLE_BLINK_WINDOW] ?: 600,
        eyeGainX = prefs[Keys.EYE_GAIN_X] ?: 2.6f,
        eyeGainY = prefs[Keys.EYE_GAIN_Y] ?: 2.8f,
        eyeOffsetX = prefs[Keys.EYE_OFFSET_X] ?: 0f,
        eyeOffsetY = prefs[Keys.EYE_OFFSET_Y] ?: 0f,
        headDeadZoneDeg = prefs[Keys.HEAD_DEAD_ZONE] ?: 9f,
        headTurnTriggerDeg = prefs[Keys.HEAD_TURN_TRIGGER] ?: 23f,
        hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
        ignoreHandOverFace = prefs[Keys.IGNORE_HAND_OVER_FACE] ?: true,
        lockEyeDuringHeadMove = prefs[Keys.LOCK_EYE_DURING_HEAD_MOVE] ?: true,
        suppressHeadWhenHandVisible = prefs[Keys.SUPPRESS_HEAD_WHEN_HAND] ?: true,
        antiJumpMaxStep = prefs[Keys.ANTI_JUMP_MAX_STEP] ?: 0.085f,
    )

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        context.ishoraDataStore.edit { prefs ->
            val next = transform(readSettings(prefs))
            prefs[Keys.CURSOR_SENSITIVITY] = next.cursorSensitivity
            prefs[Keys.SMOOTHING_FACTOR] = next.smoothingFactor
            prefs[Keys.PREVIEW_SCALE] = next.previewScale
            prefs[Keys.CURSOR_SIZE_DP] = next.cursorSizeDp
            prefs[Keys.SHOW_HANDS_ON_SCREEN] = next.showHandsOnScreen
            prefs[Keys.AUTO_MINIMIZE] = next.autoMinimizeOnReady
            prefs[Keys.BLINK_SENSITIVITY] = next.blinkSensitivity
            prefs[Keys.DOUBLE_BLINK_WINDOW] = next.doubleBlinkWindowMs
            prefs[Keys.EYE_GAIN_X] = next.eyeGainX
            prefs[Keys.EYE_GAIN_Y] = next.eyeGainY
            prefs[Keys.EYE_OFFSET_X] = next.eyeOffsetX
            prefs[Keys.EYE_OFFSET_Y] = next.eyeOffsetY
            prefs[Keys.HEAD_DEAD_ZONE] = next.headDeadZoneDeg
            prefs[Keys.HEAD_TURN_TRIGGER] = next.headTurnTriggerDeg
            prefs[Keys.HAPTIC_FEEDBACK] = next.hapticFeedback
            prefs[Keys.IGNORE_HAND_OVER_FACE] = next.ignoreHandOverFace
            prefs[Keys.LOCK_EYE_DURING_HEAD_MOVE] = next.lockEyeDuringHeadMove
            prefs[Keys.SUPPRESS_HEAD_WHEN_HAND] = next.suppressHeadWhenHandVisible
            prefs[Keys.ANTI_JUMP_MAX_STEP] = next.antiJumpMaxStep
        }
    }

    suspend fun resetDefaults() {
        context.ishoraDataStore.edit { it.clear() }
    }
}
