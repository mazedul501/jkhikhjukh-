package com.example

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.datastore.SonoraSettings
import com.example.core.model.AspectRatioPreset
import com.example.core.model.ExportConfig
import com.example.core.model.ExportQuality
import com.example.core.model.ExportResolution
import com.example.core.model.ImageMotionMode
import com.example.core.model.Song
import com.example.core.model.StudioProjectConfig
import com.example.core.model.VisualizerStyle
import com.example.feature_equalizer.AudioEffectsState
import com.example.feature_equalizer.EqPreset
import com.example.feature_export.ExportUiState
import com.example.feature_library.LibrarySnapshot
import com.example.feature_player.PlaybackUiState
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class SonoraViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SonoraApplication
    val lyricsRepository = app.lyricsRepository

    val settings: StateFlow<SonoraSettings> = app.settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SonoraSettings())

    val library: StateFlow<LibrarySnapshot> = app.musicRepository.libraryState
    val playback: StateFlow<PlaybackUiState> = app.playbackController.state
    val audioEffects: StateFlow<AudioEffectsState> = app.audioEffectsManager.state
    val exportState: StateFlow<ExportUiState> = app.videoExportManager.state

    private val _visualizerConfig = MutableStateFlow(StudioProjectConfig(projectName = "SONORA Visualizer"))
    val visualizerConfig: StateFlow<StudioProjectConfig> = _visualizerConfig.asStateFlow()

    private val _activeExportConfig = MutableStateFlow(StudioProjectConfig())
    val activeExportConfig: StateFlow<StudioProjectConfig> = _activeExportConfig.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    init {
        app.playbackController.connect()
        viewModelScope.launch {
            app.musicRepository.refreshLibrary(forceFullRescan = false)
        }
        viewModelScope.launch {
            library.collect { snap ->
                app.playbackController.updateCatalog(snap.songs)
            }
        }
    }

    fun onPermissionResult() {
        viewModelScope.launch { app.musicRepository.refreshLibrary(forceFullRescan = true) }
    }

    fun refreshLibrary(force: Boolean = true) {
        viewModelScope.launch {
            app.musicRepository.refreshLibrary(forceFullRescan = force)
            _toastEvents.tryEmit("Library scan updated")
        }
    }

    fun importAudioFile(uri: Uri, playImmediately: Boolean = true, attachToVisualizer: Boolean = false) {
        viewModelScope.launch {
            val song = app.musicRepository.importAudioUri(uri)
            if (song != null) {
                if (attachToVisualizer) {
                    attachSongToVisualizer(song)
                } else if (playImmediately) {
                    app.playbackController.playSong(song, library.value.songs + song)
                }
                _toastEvents.tryEmit("Imported: ${song.title}")
            } else {
                _toastEvents.tryEmit("Could not read selected audio file")
            }
        }
    }

    // Playback Actions
    fun playSong(song: Song, contextSongs: List<Song>) = app.playbackController.playSong(song, contextSongs)
    fun shuffleAll() {
        val all = library.value.songs
        if (all.isEmpty()) return
        if (!playback.value.shuffleEnabled) app.playbackController.toggleShuffle()
        app.playbackController.playQueue(all.shuffled(), 0)
    }

    fun playNext(song: Song) {
        app.playbackController.addToQueueNext(song)
        _toastEvents.tryEmit("Added '${song.title}' to Play Next")
    }

    fun togglePlayPause() = app.playbackController.togglePlayPause()
    fun skipNext() = app.playbackController.skipNext()
    fun skipPrevious() = app.playbackController.skipPrevious()
    fun seekTo(ms: Long) = app.playbackController.seekTo(ms)
    fun toggleShuffle() = app.playbackController.toggleShuffle()
    fun cycleRepeat() = app.playbackController.cycleRepeatMode()
    fun setSpeed(speed: Float) = app.playbackController.setPlaybackSpeed(speed)
    fun startSleepTimer(min: Int) {
        app.playbackController.startSleepTimer(min)
        _toastEvents.tryEmit("Sleep timer set for $min min")
    }

    fun cancelSleepTimer() {
        app.playbackController.cancelSleepTimer()
        _toastEvents.tryEmit("Sleep timer cancelled")
    }

    fun jumpQueueIndex(index: Int) = app.playbackController.jumpToQueueIndex(index)
    fun removeQueueIndex(index: Int) = app.playbackController.removeFromQueue(index)
    fun moveQueueItem(from: Int, to: Int) = app.playbackController.moveQueueItem(from, to)

    // Library Mutations
    fun toggleFavorite(songId: Long) {
        viewModelScope.launch { app.musicRepository.toggleFavorite(songId) }
    }

    fun updateSongTags(songId: Long, title: String, artist: String, album: String, artworkUri: String?) {
        viewModelScope.launch {
            app.musicRepository.updateSongTags(songId, title, artist, album, artworkUri)
            _toastEvents.tryEmit("Track metadata saved")
        }
    }

    fun hideFolder(path: String) = viewModelScope.launch { app.musicRepository.hideFolder(path) }
    fun unhideFolder(path: String) = viewModelScope.launch { app.musicRepository.unhideFolder(path) }

    fun createPlaylist(name: String, isFav: Boolean) {
        viewModelScope.launch {
            app.musicRepository.createPlaylist(name, isFav)
            _toastEvents.tryEmit("Created playlist '$name'")
        }
    }

    fun renamePlaylist(id: Long, newName: String) = viewModelScope.launch { app.musicRepository.renamePlaylist(id, newName) }
    fun deletePlaylist(id: Long) = viewModelScope.launch { app.musicRepository.deletePlaylist(id) }
    fun addSongToPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            app.musicRepository.addSongToPlaylist(playlistId, songId)
            _toastEvents.tryEmit("Added to playlist")
        }
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long) =
        viewModelScope.launch { app.musicRepository.removeSongFromPlaylist(playlistId, songId) }

    fun reorderPlaylistSongs(playlistId: Long, ids: List<Long>) =
        viewModelScope.launch { app.musicRepository.reorderPlaylistSongs(playlistId, ids) }

    // Equalizer & Audio Effects
    private fun persistEq() {
        val st = audioEffects.value
        viewModelScope.launch {
            app.settingsRepository.saveEqualizerState(
                enabled = st.isEqualizerEnabled,
                presetName = st.selectedPresetName,
                bandLevelsMb = st.bandLevelsDb.map { (it * 100f).roundToInt() },
                bassBoost = st.bassBoostStrength,
                virtualizer = st.virtualizerStrength,
                stereoBalance = st.stereoBalance
            )
            app.settingsRepository.setVolumeNormalization(st.volumeNormalizationEnabled)
        }
    }

    fun setEqEnabled(enabled: Boolean) { app.audioEffectsManager.setEnabled(enabled); persistEq() }
    fun applyEqPreset(preset: EqPreset) { app.audioEffectsManager.applyPreset(preset); persistEq() }
    fun setEqBand(idx: Int, db: Float) { app.audioEffectsManager.setBandLevel(idx, db); persistEq() }
    fun setBassBoost(strength: Int) { app.audioEffectsManager.setBassBoost(strength); persistEq() }
    fun setVirtualizer(strength: Int) { app.audioEffectsManager.setVirtualizer(strength); persistEq() }
    fun setStereoBalance(balance: Float) { app.audioEffectsManager.setStereoBalance(balance); persistEq() }
    fun setVolumeNormalization(enabled: Boolean) { app.audioEffectsManager.setVolumeNormalization(enabled); persistEq() }

    // Visualizer Studio
    fun updateVisualizerConfig(config: StudioProjectConfig) {
        _visualizerConfig.value = config
    }

    fun attachSongToVisualizer(song: Song) {
        _visualizerConfig.value = _visualizerConfig.value.copy(
            projectName = "${song.title} Visualizer",
            songId = song.id,
            songUri = song.contentUri.toString(),
            songTitle = song.title,
            songArtist = song.artist,
            songDurationMs = song.durationMs,
            audioStartMs = 0L,
            photoUri = _visualizerConfig.value.photoUri ?: song.artworkUri?.toString(),
            visualizerStyle = settings.value.defaultVisualizerStyle,
            imageMotionMode = settings.value.defaultImageMotion
        )
        app.playbackController.playSong(song, library.value.songs)
    }

    fun toggleVisualizerPreviewPlay() {
        val cfg = _visualizerConfig.value
        val cur = playback.value.currentSong
        if (cfg.songUri != null && cur?.contentUri?.toString() != cfg.songUri) {
            val match = library.value.songs.firstOrNull { it.contentUri.toString() == cfg.songUri }
            if (match != null) {
                app.playbackController.playSong(match, listOf(match))
                return
            }
        }
        app.playbackController.togglePlayPause()
    }

    // Video Export
    fun prepareExport(config: StudioProjectConfig) {
        _activeExportConfig.value = config
        app.videoExportManager.resetState()
    }

    fun startExport(projectConfig: StudioProjectConfig, exportConfig: ExportConfig) {
        app.playbackController.pause()
        app.videoExportManager.startExport(projectConfig, exportConfig)
    }

    fun cancelExport() = app.videoExportManager.cancelExport()
    fun resetExport() = app.videoExportManager.resetState()
    fun buildShareIntent(uri: Uri, title: String) = app.videoExportManager.buildShareIntent(uri, title)
    fun buildPreviewIntent(uri: Uri) = app.videoExportManager.buildPreviewIntent(uri)

    fun saveCompletedToGallery(completed: ExportUiState.Completed) {
        app.videoExportManager.saveCompletedToGallery(completed)
        _toastEvents.tryEmit("Saved to Gallery (Movies/SONORA)")
    }

    fun showMessage(message: String) {
        _toastEvents.tryEmit(message)
    }

    // Settings
    fun setThemeMode(m: ThemeMode) = viewModelScope.launch { app.settingsRepository.setThemeMode(m) }
    fun setAccentId(id: String) = viewModelScope.launch { app.settingsRepository.setAccentId(id) }
    fun setUseDynamicColor(e: Boolean) = viewModelScope.launch { app.settingsRepository.setUseDynamicColor(e) }
    fun setExcludeShortUnderSec(s: Int) = viewModelScope.launch { app.settingsRepository.setExcludeShortUnderSec(s) }
    fun setCrossfadeSeconds(s: Int) = viewModelScope.launch { app.settingsRepository.setCrossfadeSeconds(s) }
    fun setGaplessEnabled(e: Boolean) = viewModelScope.launch { app.settingsRepository.setGaplessEnabled(e) }
    fun setSleepDefaultMin(m: Int) = viewModelScope.launch { app.settingsRepository.setSleepTimerDefaultMin(m) }
    fun setDefaultVizStyle(s: VisualizerStyle) = viewModelScope.launch { app.settingsRepository.setDefaultVisualizerStyle(s) }
    fun setDefaultImageMotion(m: ImageMotionMode) = viewModelScope.launch { app.settingsRepository.setDefaultImageMotion(m) }
    fun setDefaultResolution(r: ExportResolution) = viewModelScope.launch { app.settingsRepository.setDefaultExportResolution(r) }
    fun setDefaultAspectRatio(a: AspectRatioPreset) = viewModelScope.launch { app.settingsRepository.setDefaultAspectRatio(a) }
    fun setDefaultQuality(q: ExportQuality) = viewModelScope.launch { app.settingsRepository.setDefaultExportQuality(q) }
    fun setDefaultFps(fps: Int) = viewModelScope.launch { app.settingsRepository.setDefaultFps(fps) }
    fun setDefaultWatermark(e: Boolean) = viewModelScope.launch { app.settingsRepository.setDefaultWatermark(e) }
    fun setDefaultFontKey(k: String) = viewModelScope.launch { app.settingsRepository.setDefaultFontKey(k) }
}
