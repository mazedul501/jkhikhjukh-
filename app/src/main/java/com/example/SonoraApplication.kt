package com.example

import android.app.Application
import com.example.core.database.SonoraDatabase
import com.example.core.datastore.SettingsRepository
import com.example.feature_equalizer.AudioEffectsManager
import com.example.feature_export.VideoExportManager
import com.example.feature_library.MusicRepository
import com.example.feature_lyrics.LyricsRepository
import com.example.feature_player.PlaybackController
import com.example.feature_projects.ProjectRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Lightweight Application container with lazy initialization so Creative Studio
 * and MediaCodec Video Exporter do not load until the user opens those modules.
 */
class SonoraApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: SonoraDatabase by lazy { SonoraDatabase.getInstance(this) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
    val musicRepository: MusicRepository by lazy { MusicRepository(this, database, settingsRepository) }
    val lyricsRepository: LyricsRepository by lazy { LyricsRepository(database) }
    val audioEffectsManager: AudioEffectsManager by lazy { AudioEffectsManager() }
    val playbackController: PlaybackController by lazy { PlaybackController(this, database, settingsRepository) }

    // Lazily instantiated only when Creative Studio / Export is opened
    val projectRepository: ProjectRepository by lazy { ProjectRepository(this, database) }
    val videoExportManager: VideoExportManager by lazy { VideoExportManager(this) }

    override fun onCreate() {
        super.onCreate()
        // Restore persisted equalizer & audio effect state cleanly on IO dispatcher
        appScope.launch {
            val saved = settingsRepository.settingsFlow.first()
            audioEffectsManager.restoreSavedSettings(
                enabled = saved.eqEnabled,
                presetName = saved.eqPresetName,
                bandLevelsMbCsv = saved.eqBandOffsetsCsv,
                bassBoostStrength = saved.bassBoostStrength,
                virtualizerStrength = saved.virtualizerStrength,
                stereoBalance = saved.stereoBalance,
                volumeNormalization = saved.volumeNormalization
            )
        }
    }
}
