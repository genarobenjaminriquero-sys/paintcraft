package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CameraMode
import com.example.model.ControlScheme
import com.example.model.GameOptions
import com.example.model.PlayerSkinPresets
import com.example.model.ScreenOrientationPref
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.optionsDataStore by preferencesDataStore(name = "paintcraft_options")

class OptionsStore(private val context: Context) {
    private object Keys {
        val CAMERA_MODE = stringPreferencesKey("camera_mode")
        val CONTROL_SCHEME = stringPreferencesKey("control_scheme")
        val ORIENTATION_PREF = stringPreferencesKey("orientation_pref")
        val LOOK_SENS = floatPreferencesKey("look_sens")
        val FOV = floatPreferencesKey("fov")
        val RENDER_DIST = intPreferencesKey("render_dist")
        val AUTO_JUMP = booleanPreferencesKey("auto_jump")
        val LEFT_HANDED = booleanPreferencesKey("left_handed")
        val INVERT_Y = booleanPreferencesKey("invert_y")
        val VIEW_BOBBING = booleanPreferencesKey("view_bobbing")
        val HUD_SCALE = floatPreferencesKey("hud_scale")
        val HUD_OPACITY = floatPreferencesKey("hud_opacity")
        val SOUND = booleanPreferencesKey("sound")
        val HAPTICS = booleanPreferencesKey("haptics")
        val SHOW_COORDS = booleanPreferencesKey("show_coords")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val TURN_WHEN_MOVING = booleanPreferencesKey("turn_when_moving")
        val DAY_CYCLE_MINUTES = floatPreferencesKey("day_cycle_minutes")
        val PLAYER_NAME = stringPreferencesKey("player_name")
        val PLAYER_SKIN = stringPreferencesKey("player_skin_pixels")
    }

    private fun decodeSkin(raw: String?): List<Int> {
        if (raw.isNullOrBlank()) return PlayerSkinPresets.defaultWhiteBlackEyes()
        val parsed = raw.split(',').mapNotNull { it.toIntOrNull() }
        return if (parsed.size == 256) parsed else PlayerSkinPresets.defaultWhiteBlackEyes()
    }

    private fun encodeSkin(pixels: List<Int>): String =
        if (pixels.size == 256) pixels.joinToString(",") else PlayerSkinPresets.defaultWhiteBlackEyes().joinToString(",")

    private fun mapPrefs(prefs: androidx.datastore.preferences.core.Preferences): GameOptions {
        return GameOptions(
            cameraMode = runCatching { CameraMode.valueOf(prefs[Keys.CAMERA_MODE] ?: "") }.getOrDefault(CameraMode.FIRST_PERSON),
            controlScheme = runCatching { ControlScheme.valueOf(prefs[Keys.CONTROL_SCHEME] ?: "") }.getOrDefault(ControlScheme.JOYSTICK),
            orientationPref = runCatching { ScreenOrientationPref.valueOf(prefs[Keys.ORIENTATION_PREF] ?: "") }.getOrDefault(ScreenOrientationPref.AUTO),
            lookSensitivity = prefs[Keys.LOOK_SENS] ?: 1.0f,
            fovDegrees = prefs[Keys.FOV] ?: 72f,
            renderDistanceChunks = prefs[Keys.RENDER_DIST] ?: 3,
            autoJump = prefs[Keys.AUTO_JUMP] ?: true,
            leftHandedControls = prefs[Keys.LEFT_HANDED] ?: false,
            invertYAxis = prefs[Keys.INVERT_Y] ?: false,
            viewBobbing = prefs[Keys.VIEW_BOBBING] ?: true,
            hudScale = prefs[Keys.HUD_SCALE] ?: 1.0f,
            hudOpacity = prefs[Keys.HUD_OPACITY] ?: 0.88f,
            soundEnabled = prefs[Keys.SOUND] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            showCoordinates = prefs[Keys.SHOW_COORDS] ?: true,
            darkMenuTheme = prefs[Keys.DARK_THEME] ?: false,
            turnWhenMoving = prefs[Keys.TURN_WHEN_MOVING] ?: true,
            dayCycleMinutes = prefs[Keys.DAY_CYCLE_MINUTES] ?: 3.0f,
            playerName = prefs[Keys.PLAYER_NAME] ?: "Painter",
            playerSkinPixels = decodeSkin(prefs[Keys.PLAYER_SKIN])
        )
    }

    val optionsFlow: Flow<GameOptions> = context.optionsDataStore.data.map { mapPrefs(it) }

    suspend fun updateOptions(transform: (GameOptions) -> GameOptions) {
        context.optionsDataStore.edit { prefs ->
            val current = mapPrefs(prefs)
            val next = transform(current)
            prefs[Keys.CAMERA_MODE] = next.cameraMode.name
            prefs[Keys.CONTROL_SCHEME] = next.controlScheme.name
            prefs[Keys.ORIENTATION_PREF] = next.orientationPref.name
            prefs[Keys.LOOK_SENS] = next.lookSensitivity
            prefs[Keys.FOV] = next.fovDegrees
            prefs[Keys.RENDER_DIST] = next.renderDistanceChunks
            prefs[Keys.AUTO_JUMP] = next.autoJump
            prefs[Keys.LEFT_HANDED] = next.leftHandedControls
            prefs[Keys.INVERT_Y] = next.invertYAxis
            prefs[Keys.VIEW_BOBBING] = next.viewBobbing
            prefs[Keys.HUD_SCALE] = next.hudScale
            prefs[Keys.HUD_OPACITY] = next.hudOpacity
            prefs[Keys.SOUND] = next.soundEnabled
            prefs[Keys.HAPTICS] = next.hapticsEnabled
            prefs[Keys.SHOW_COORDS] = next.showCoordinates
            prefs[Keys.DARK_THEME] = next.darkMenuTheme
            prefs[Keys.TURN_WHEN_MOVING] = next.turnWhenMoving
            prefs[Keys.DAY_CYCLE_MINUTES] = next.dayCycleMinutes
            prefs[Keys.PLAYER_NAME] = next.playerName
            prefs[Keys.PLAYER_SKIN] = encodeSkin(next.playerSkinPixels)
        }
    }
}
