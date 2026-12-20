package com.example.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AspectRatioPreset
import com.example.core.model.ExportQuality
import com.example.core.model.ExportResolution
import com.example.core.model.ImageMotionMode
import com.example.core.model.RepeatModeState
import com.example.core.model.VisualizerStyle
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sonoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "sonora_settings")

data class SonoraSettings(
    // Appearance
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentId: String = "crimson",
    val useDynamicColor: Boolean = false,
    // Music
    val playbackSpeed: Float = 1.0f,
    val crossfadeSeconds: Int = 0,
    val gaplessEnabled: Boolean = true,
    val volumeNormalization: Boolean = false,
    val excludeShortUnderSec: Int = 10,
    val sleepTimerDefaultMin: Int = 30,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.OFF,
    val lastPlayedSongId: Long = -1L,
    val lastPlayedPositionMs: Long = 0L,
    // Audio Effects
    val eqEnabled: Boolean = false,
    val eqPresetName: String = "Flat",
    val eqBandOffsetsCsv: String = "0,0,0,0,0,0,0,0,0,0",
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val stereoBalance: Float = 0f,
    // Visualizer Defaults
    val defaultVisualizerStyle: VisualizerStyle = VisualizerStyle.CIRCULAR_SPECTRUM,
    val defaultImageMotion: ImageMotionMode = ImageMotionMode.BEAT_ZOOM,
    val defaultVisualizerColorArgb: Long = 0xFFFF2442,
    val defaultExportResolution: ExportResolution = ExportResolution.HD_720P,
    // Creative Studio Defaults
    val defaultAspectRatio: AspectRatioPreset = AspectRatioPreset.VERTICAL_9_16,
    val defaultExportQuality: ExportQuality = ExportQuality.HIGH,
    val defaultFps: Int = 30,
    val defaultWatermark: Boolean = false,
    val defaultFontKey: String = "hind_siliguri"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_ID = stringPreferencesKey("accent_id")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val CROSSFADE_SECONDS = intPreferencesKey("crossfade_seconds")
        val GAPLESS_ENABLED = booleanPreferencesKey("gapless_enabled")
        val VOLUME_NORMALIZATION = booleanPreferencesKey("volume_normalization")
        val EXCLUDE_SHORT_SEC = intPreferencesKey("exclude_short_sec")
        val SLEEP_TIMER_DEFAULT_MIN = intPreferencesKey("sleep_timer_default_min")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val LAST_PLAYED_SONG_ID = longPreferencesKey("last_played_song_id")
        val LAST_PLAYED_POSITION_MS = longPreferencesKey("last_played_position_ms")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET_NAME = stringPreferencesKey("eq_preset_name")
        val EQ_BANDS_CSV = stringPreferencesKey("eq_bands_csv")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val VIRTUALIZER = intPreferencesKey("virtualizer")
        val STEREO_BALANCE = floatPreferencesKey("stereo_balance")
        val DEFAULT_VIZ_STYLE = stringPreferencesKey("default_viz_style")
        val DEFAULT_IMAGE_MOTION = stringPreferencesKey("default_image_motion")
        val DEFAULT_VIZ_COLOR = longPreferencesKey("default_viz_color")
        val DEFAULT_EXPORT_RES = stringPreferencesKey("default_export_res")
        val DEFAULT_ASPECT_RATIO = stringPreferencesKey("default_aspect_ratio")
        val DEFAULT_EXPORT_QUALITY = stringPreferencesKey("default_export_quality")
        val DEFAULT_FPS = intPreferencesKey("default_fps")
        val DEFAULT_WATERMARK = booleanPreferencesKey("default_watermark")
        val DEFAULT_FONT_KEY = stringPreferencesKey("default_font_key")
    }

    val settingsFlow: Flow<SonoraSettings> = context.sonoraDataStore.data.map { prefs ->
        SonoraSettings(
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.key),
            accentId = prefs[Keys.ACCENT_ID] ?: "crimson",
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false,
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            crossfadeSeconds = prefs[Keys.CROSSFADE_SECONDS] ?: 0,
            gaplessEnabled = prefs[Keys.GAPLESS_ENABLED] ?: true,
            volumeNormalization = prefs[Keys.VOLUME_NORMALIZATION] ?: false,
            excludeShortUnderSec = prefs[Keys.EXCLUDE_SHORT_SEC] ?: 10,
            sleepTimerDefaultMin = prefs[Keys.SLEEP_TIMER_DEFAULT_MIN] ?: 30,
            shuffleEnabled = prefs[Keys.SHUFFLE_ENABLED] ?: false,
            repeatMode = RepeatModeState.fromKey(prefs[Keys.REPEAT_MODE] ?: RepeatModeState.OFF.key),
            lastPlayedSongId = prefs[Keys.LAST_PLAYED_SONG_ID] ?: -1L,
            lastPlayedPositionMs = prefs[Keys.LAST_PLAYED_POSITION_MS] ?: 0L,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
            eqPresetName = prefs[Keys.EQ_PRESET_NAME] ?: "Flat",
            eqBandOffsetsCsv = prefs[Keys.EQ_BANDS_CSV] ?: "0,0,0,0,0,0,0,0,0,0",
            bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 0,
            virtualizerStrength = prefs[Keys.VIRTUALIZER] ?: 0,
            stereoBalance = prefs[Keys.STEREO_BALANCE] ?: 0f,
            defaultVisualizerStyle = VisualizerStyle.fromKey(
                prefs[Keys.DEFAULT_VIZ_STYLE] ?: VisualizerStyle.CIRCULAR_SPECTRUM.key
            ),
            defaultImageMotion = ImageMotionMode.fromKey(
                prefs[Keys.DEFAULT_IMAGE_MOTION] ?: ImageMotionMode.BEAT_ZOOM.key
            ),
            defaultVisualizerColorArgb = prefs[Keys.DEFAULT_VIZ_COLOR] ?: 0xFFFF2442,
            defaultExportResolution = ExportResolution.fromKey(
                prefs[Keys.DEFAULT_EXPORT_RES] ?: ExportResolution.HD_720P.key
            ),
            defaultAspectRatio = AspectRatioPreset.fromKey(
                prefs[Keys.DEFAULT_ASPECT_RATIO] ?: AspectRatioPreset.VERTICAL_9_16.key
            ),
            defaultExportQuality = ExportQuality.fromKey(
                prefs[Keys.DEFAULT_EXPORT_QUALITY] ?: ExportQuality.HIGH.key
            ),
            defaultFps = prefs[Keys.DEFAULT_FPS] ?: 30,
            defaultWatermark = prefs[Keys.DEFAULT_WATERMARK] ?: false,
            defaultFontKey = prefs[Keys.DEFAULT_FONT_KEY] ?: "hind_siliguri"
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) = update { it[Keys.THEME_MODE] = mode.key }
    suspend fun setAccentId(id: String) = update { it[Keys.ACCENT_ID] = id }
    suspend fun setUseDynamicColor(enabled: Boolean) = update { it[Keys.USE_DYNAMIC_COLOR] = enabled }
    suspend fun setPlaybackSpeed(speed: Float) = update { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    suspend fun setCrossfadeSeconds(seconds: Int) = update { it[Keys.CROSSFADE_SECONDS] = seconds.coerceIn(0, 12) }
    suspend fun setGaplessEnabled(enabled: Boolean) = update { it[Keys.GAPLESS_ENABLED] = enabled }
    suspend fun setVolumeNormalization(enabled: Boolean) = update { it[Keys.VOLUME_NORMALIZATION] = enabled }
    suspend fun setExcludeShortUnderSec(seconds: Int) = update { it[Keys.EXCLUDE_SHORT_SEC] = seconds.coerceIn(0, 60) }
    suspend fun setSleepTimerDefaultMin(minutes: Int) = update { it[Keys.SLEEP_TIMER_DEFAULT_MIN] = minutes }
    suspend fun setShuffleEnabled(enabled: Boolean) = update { it[Keys.SHUFFLE_ENABLED] = enabled }
    suspend fun setRepeatMode(mode: RepeatModeState) = update { it[Keys.REPEAT_MODE] = mode.key }

    suspend fun saveLastPlayback(songId: Long, positionMs: Long) = update {
        it[Keys.LAST_PLAYED_SONG_ID] = songId
        it[Keys.LAST_PLAYED_POSITION_MS] = positionMs.coerceAtLeast(0L)
    }

    suspend fun saveEqualizerState(
        enabled: Boolean,
        presetName: String,
        bandLevelsMb: List<Int>,
        bassBoost: Int,
        virtualizer: Int,
        stereoBalance: Float
    ) = update {
        it[Keys.EQ_ENABLED] = enabled
        it[Keys.EQ_PRESET_NAME] = presetName
        it[Keys.EQ_BANDS_CSV] = bandLevelsMb.joinToString(",")
        it[Keys.BASS_BOOST] = bassBoost.coerceIn(0, 1000)
        it[Keys.VIRTUALIZER] = virtualizer.coerceIn(0, 1000)
        it[Keys.STEREO_BALANCE] = stereoBalance.coerceIn(-1f, 1f)
    }

    suspend fun setDefaultVisualizerStyle(style: VisualizerStyle) = update { it[Keys.DEFAULT_VIZ_STYLE] = style.key }
    suspend fun setDefaultImageMotion(mode: ImageMotionMode) = update { it[Keys.DEFAULT_IMAGE_MOTION] = mode.key }
    suspend fun setDefaultVisualizerColor(argb: Long) = update { it[Keys.DEFAULT_VIZ_COLOR] = argb }
    suspend fun setDefaultExportResolution(res: ExportResolution) = update { it[Keys.DEFAULT_EXPORT_RES] = res.key }
    suspend fun setDefaultAspectRatio(ratio: AspectRatioPreset) = update { it[Keys.DEFAULT_ASPECT_RATIO] = ratio.key }
    suspend fun setDefaultExportQuality(quality: ExportQuality) = update { it[Keys.DEFAULT_EXPORT_QUALITY] = quality.key }
    suspend fun setDefaultFps(fps: Int) = update { it[Keys.DEFAULT_FPS] = fps }
    suspend fun setDefaultWatermark(enabled: Boolean) = update { it[Keys.DEFAULT_WATERMARK] = enabled }
    suspend fun setDefaultFontKey(fontKey: String) = update { it[Keys.DEFAULT_FONT_KEY] = fontKey }

    private suspend fun update(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.sonoraDataStore.edit(block)
    }
}
