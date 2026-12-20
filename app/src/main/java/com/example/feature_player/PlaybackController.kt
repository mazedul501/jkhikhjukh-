package com.example.feature_player

import android.content.ComponentName
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.palette.graphics.Palette
import com.example.core.database.SavedQueueEntity
import com.example.core.database.SonoraDatabase
import com.example.core.datastore.SettingsRepository
import com.example.core.model.RepeatModeState
import com.example.core.model.Song
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlaybackUiState(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.OFF,
    val playbackSpeed: Float = 1.0f,
    val sleepTimerRemainingSec: Int? = null,
    val artworkVibrantArgb: Long = 0xFF8B75FF,
    val artworkDarkMutedArgb: Long = 0xFF1A172B,
    val playbackError: String? = null,
    val isConnected: Boolean = false
)

class PlaybackController(
    private val context: Context,
    private val database: SonoraDatabase,
    private val settingsRepository: SettingsRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private var positionJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var lastRecordedSongId: Long = -1L
    private var crossfadeSec: Int = 0
    private var lastPositionSaveMs: Long = 0L

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val songCatalogById = mutableMapOf<Long, Song>()

    init {
        scope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                crossfadeSec = settings.crossfadeSeconds
                mediaController?.let { ctrl ->
                    if (ctrl.playbackParameters.speed != settings.playbackSpeed) {
                        ctrl.playbackParameters = PlaybackParameters(settings.playbackSpeed)
                    }
                }
                _state.update { it.copy(playbackSpeed = settings.playbackSpeed) }
            }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, SonoraPlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val controller = future.get()
                mediaController = controller
                attachListener(controller)
                _state.update { it.copy(isConnected = true) }
                scope.launch { restoreSettingsAndQueue(controller) }
                startPositionTicker()
            }.onFailure { err ->
                _state.update { it.copy(playbackError = "Playback engine failed to connect: ${err.message}") }
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun updateCatalog(songs: List<Song>) {
        songs.forEach { songCatalogById[it.id] = it }
        // Sync currentSong metadata (e.g. favorite status, custom tags)
        val currentId = _state.value.currentSong?.id
        if (currentId != null) {
            songCatalogById[currentId]?.let { refreshed ->
                _state.update { st ->
                    st.copy(
                        currentSong = refreshed,
                        queue = st.queue.map { q -> songCatalogById[q.id] ?: q }
                    )
                }
            }
        }
    }

    private suspend fun restoreSettingsAndQueue(controller: MediaController) {
        val settings = settingsRepository.settingsFlow.first()
        controller.shuffleModeEnabled = settings.shuffleEnabled
        controller.repeatMode = settings.repeatMode.toPlayerRepeatMode()
        controller.playbackParameters = PlaybackParameters(settings.playbackSpeed)

        if (controller.mediaItemCount == 0) {
            val saved = withContext(Dispatchers.IO) { database.savedQueueDao().getSavedQueue() }
            if (saved.isNotEmpty()) {
                val restoredSongs = saved.map { entity ->
                    songCatalogById[entity.songId] ?: Song(
                        id = entity.songId,
                        title = entity.title,
                        artist = entity.artist,
                        album = entity.album,
                        albumId = 0L,
                        durationMs = entity.durationMs,
                        contentUri = Uri.parse(entity.songUri),
                        artworkUri = entity.artworkUri?.let(Uri::parse),
                        folderPath = "",
                        folderName = "",
                        genre = "",
                        dateAddedSec = 0L,
                        sizeBytes = 0L,
                        mimeType = "audio/*",
                        displayName = entity.title
                    )
                }
                val startIdx = restoredSongs.indexOfFirst { it.id == settings.lastPlayedSongId }.coerceAtLeast(0)
                val items = restoredSongs.map { it.toMediaItem() }
                controller.setMediaItems(items, startIdx, settings.lastPlayedPositionMs)
                controller.prepare()
                _state.update {
                    it.copy(
                        queue = restoredSongs,
                        currentIndex = startIdx,
                        currentSong = restoredSongs.getOrNull(startIdx),
                        positionMs = settings.lastPlayedPositionMs,
                        durationMs = restoredSongs.getOrNull(startIdx)?.durationMs ?: 0L,
                        shuffleEnabled = settings.shuffleEnabled,
                        repeatMode = settings.repeatMode
                    )
                }
                restoredSongs.getOrNull(startIdx)?.artworkUri?.let { extractPaletteAsync(it) }
            }
        } else {
            syncFromController(controller)
        }
    }

    private fun attachListener(controller: MediaController) {
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying, playbackError = null) }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                syncFromController(controller)
                val songId = mediaItem?.mediaId?.toLongOrNull() ?: return
                if (songId != lastRecordedSongId) {
                    lastRecordedSongId = songId
                    scope.launch(Dispatchers.IO) {
                        database.songStatsDao().recordPlay(songId)
                        settingsRepository.saveLastPlayback(songId, 0L)
                    }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                syncFromController(controller)
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _state.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                _state.update { it.copy(repeatMode = repeatMode.toRepeatModeState()) }
            }

            override fun onPlayerError(error: PlaybackException) {
                _state.update {
                    it.copy(
                        isPlaying = false,
                        playbackError = "Unable to play track (${error.errorCodeName}). File may be moved or unsupported."
                    )
                }
            }
        })
    }

    private fun syncFromController(controller: MediaController) {
        val index = controller.currentMediaItemIndex
        val currentQueue = _state.value.queue
        val mediaId = controller.currentMediaItem?.mediaId?.toLongOrNull()
        val resolvedSong = (mediaId?.let { songCatalogById[it] })
            ?: currentQueue.getOrNull(index)

        val prevArt = _state.value.currentSong?.artworkUri
        _state.update {
            it.copy(
                currentIndex = index,
                currentSong = resolvedSong,
                isPlaying = controller.isPlaying,
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = controller.duration.takeIf { d -> d > 0L } ?: resolvedSong?.durationMs ?: 0L,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = controller.repeatMode.toRepeatModeState()
            )
        }
        if (resolvedSong?.artworkUri != prevArt) {
            extractPaletteAsync(resolvedSong?.artworkUri)
        }
    }

    private fun startPositionTicker() {
        positionJob?.cancel()
        positionJob = scope.launch {
            while (isActive) {
                val ctrl = mediaController
                if (ctrl != null) {
                    val pos = ctrl.currentPosition.coerceAtLeast(0L)
                    val dur = ctrl.duration.takeIf { it > 0L } ?: _state.value.durationMs
                    _state.update { it.copy(positionMs = pos, durationMs = dur, isPlaying = ctrl.isPlaying) }

                    // Crossfade smooth volume envelope near track boundaries when enabled
                    if (crossfadeSec > 0 && ctrl.isPlaying && dur > crossfadeSec * 2000L) {
                        val fadeMs = crossfadeSec * 1000L
                        val remaining = dur - pos
                        val vol = when {
                            remaining in 0..fadeMs -> (remaining.toFloat() / fadeMs.toFloat()).coerceIn(0.15f, 1f)
                            pos in 0..fadeMs -> (pos.toFloat() / fadeMs.toFloat()).coerceIn(0.2f, 1f)
                            else -> 1f
                        }
                        if (ctrl.volume != vol) ctrl.volume = vol
                    } else if (ctrl.volume != 1f && sleepTimerJob == null) {
                        ctrl.volume = 1f
                    }

                    // Periodically persist playback position every 5s for reliable resumption
                    val now = System.currentTimeMillis()
                    val currentId = _state.value.currentSong?.id
                    if (currentId != null && ctrl.isPlaying && now - lastPositionSaveMs > 5000L) {
                        lastPositionSaveMs = now
                        scope.launch(Dispatchers.IO) {
                            settingsRepository.saveLastPlayback(currentId, pos)
                        }
                    }
                }
                delay(250L)
            }
        }
    }

    fun playQueue(songs: List<Song>, startIndex: Int = 0) {
        if (songs.isEmpty()) return
        val safeIdx = startIndex.coerceIn(0, songs.lastIndex)
        songs.forEach { songCatalogById[it.id] = it }

        val ctrl = mediaController
        if (ctrl != null) {
            ctrl.setMediaItems(songs.map { it.toMediaItem() }, safeIdx, 0L)
            ctrl.prepare()
            ctrl.play()
        }
        val target = songs[safeIdx]
        _state.update {
            it.copy(
                queue = songs,
                currentIndex = safeIdx,
                currentSong = target,
                positionMs = 0L,
                durationMs = target.durationMs,
                isPlaying = true,
                playbackError = null
            )
        }
        extractPaletteAsync(target.artworkUri)
        persistQueueAsync(songs, target.id)
    }

    fun playSong(song: Song, contextSongs: List<Song>) {
        val list = if (contextSongs.any { it.id == song.id }) contextSongs else listOf(song)
        val idx = list.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        playQueue(list, idx)
    }

    fun addToQueueNext(song: Song) {
        val ctrl = mediaController ?: return
        songCatalogById[song.id] = song
        val currentQueue = _state.value.queue.toMutableList()
        val insertIndex = (_state.value.currentIndex + 1).coerceIn(0, currentQueue.size)
        currentQueue.add(insertIndex, song)
        ctrl.addMediaItem(insertIndex, song.toMediaItem())
        _state.update { it.copy(queue = currentQueue) }
        persistQueueAsync(currentQueue, _state.value.currentSong?.id)
    }

    fun removeFromQueue(index: Int) {
        val ctrl = mediaController ?: return
        val currentQueue = _state.value.queue.toMutableList()
        if (index !in currentQueue.indices) return
        currentQueue.removeAt(index)
        ctrl.removeMediaItem(index)
        _state.update {
            it.copy(
                queue = currentQueue,
                currentIndex = ctrl.currentMediaItemIndex,
                currentSong = currentQueue.getOrNull(ctrl.currentMediaItemIndex)
            )
        }
        persistQueueAsync(currentQueue, _state.value.currentSong?.id)
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val ctrl = mediaController ?: return
        val currentQueue = _state.value.queue.toMutableList()
        if (fromIndex !in currentQueue.indices || toIndex !in currentQueue.indices) return
        val item = currentQueue.removeAt(fromIndex)
        currentQueue.add(toIndex, item)
        ctrl.moveMediaItem(fromIndex, toIndex)
        _state.update { it.copy(queue = currentQueue, currentIndex = ctrl.currentMediaItemIndex) }
        persistQueueAsync(currentQueue, _state.value.currentSong?.id)
    }

    fun jumpToQueueIndex(index: Int) {
        val ctrl = mediaController ?: return
        if (index !in _state.value.queue.indices) return
        ctrl.seekToDefaultPosition(index)
        ctrl.play()
    }

    fun togglePlayPause() {
        val ctrl = mediaController ?: return
        if (ctrl.isPlaying) {
            ctrl.pause()
        } else {
            if (ctrl.playbackState == Player.STATE_ENDED) {
                ctrl.seekTo(0L)
            }
            ctrl.play()
        }
    }

    fun pause() {
        mediaController?.pause()
    }

    fun skipNext() {
        val ctrl = mediaController ?: return
        if (ctrl.hasNextMediaItem()) {
            ctrl.seekToNextMediaItem()
            ctrl.play()
        } else if (ctrl.mediaItemCount > 0) {
            ctrl.seekTo(0, 0L)
            ctrl.play()
        }
    }

    fun skipPrevious() {
        val ctrl = mediaController ?: return
        if (ctrl.currentPosition > 3500L) {
            ctrl.seekTo(0L)
        } else if (ctrl.hasPreviousMediaItem()) {
            ctrl.seekToPreviousMediaItem()
            ctrl.play()
        } else {
            ctrl.seekTo(0L)
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        mediaController?.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun toggleShuffle() {
        val next = !_state.value.shuffleEnabled
        mediaController?.shuffleModeEnabled = next
        _state.update { it.copy(shuffleEnabled = next) }
        scope.launch(Dispatchers.IO) { settingsRepository.setShuffleEnabled(next) }
    }

    fun cycleRepeatMode() {
        val next = _state.value.repeatMode.next()
        mediaController?.repeatMode = next.toPlayerRepeatMode()
        _state.update { it.copy(repeatMode = next) }
        scope.launch(Dispatchers.IO) { settingsRepository.setRepeatMode(next) }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        mediaController?.playbackParameters = PlaybackParameters(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
        scope.launch(Dispatchers.IO) { settingsRepository.setPlaybackSpeed(clamped) }
    }

    fun startSleepTimer(minutes: Int) {
        cancelSleepTimer()
        if (minutes <= 0) return
        sleepTimerJob = scope.launch {
            var remaining = minutes * 60
            while (remaining > 0 && isActive) {
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
                // Gentle 5-second fade out before sleep pause
                if (remaining <= 5) {
                    mediaController?.volume = (remaining / 5f).coerceIn(0.05f, 1f)
                }
                delay(1000L)
                remaining--
            }
            mediaController?.pause()
            mediaController?.volume = 1f
            _state.update { it.copy(sleepTimerRemainingSec = null, isPlaying = false) }
            sleepTimerJob = null
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        mediaController?.volume = 1f
        _state.update { it.copy(sleepTimerRemainingSec = null) }
    }

    fun clearError() {
        _state.update { it.copy(playbackError = null) }
    }

    private fun persistQueueAsync(songs: List<Song>, currentSongId: Long?) {
        scope.launch(Dispatchers.IO) {
            val entities = songs.take(250).mapIndexed { index, s ->
                SavedQueueEntity(
                    position = index,
                    songId = s.id,
                    songUri = s.contentUri.toString(),
                    title = s.title,
                    artist = s.artist,
                    album = s.album,
                    durationMs = s.durationMs,
                    artworkUri = s.artworkUri?.toString()
                )
            }
            database.savedQueueDao().replaceQueue(entities)
            if (currentSongId != null) {
                settingsRepository.saveLastPlayback(currentSongId, 0L)
            }
        }
    }

    private fun extractPaletteAsync(artworkUri: Uri?) {
        if (artworkUri == null) {
            _state.update {
                it.copy(artworkVibrantArgb = 0xFF8B75FF, artworkDarkMutedArgb = 0xFF1A172B)
            }
            return
        }
        scope.launch(Dispatchers.IO) {
            val colors = runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                context.contentResolver.openInputStream(artworkUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)
                }?.let { bmp ->
                    val palette = Palette.from(bmp).generate()
                    bmp.recycle()
                    val vibrant = palette.getVibrantColor(
                        palette.getLightVibrantColor(0xFF8B75FF.toInt())
                    )
                    val dark = palette.getDarkMutedColor(
                        palette.getDarkVibrantColor(0xFF1A172B.toInt())
                    )
                    (vibrant.toLong() and 0xFFFFFFFFL) to (dark.toLong() and 0xFFFFFFFFL)
                }
            }.getOrNull()

            _state.update {
                it.copy(
                    artworkVibrantArgb = colors?.first ?: 0xFF8B75FF,
                    artworkDarkMutedArgb = colors?.second ?: 0xFF1A172B
                )
            }
        }
    }

    private fun Song.toMediaItem(): MediaItem = MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(contentUri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(artworkUri)
                .build()
        )
        .build()

    private fun RepeatModeState.toPlayerRepeatMode(): Int = when (this) {
        RepeatModeState.OFF -> Player.REPEAT_MODE_OFF
        RepeatModeState.ALL -> Player.REPEAT_MODE_ALL
        RepeatModeState.ONE -> Player.REPEAT_MODE_ONE
    }

    private fun Int.toRepeatModeState(): RepeatModeState = when (this) {
        Player.REPEAT_MODE_ALL -> RepeatModeState.ALL
        Player.REPEAT_MODE_ONE -> RepeatModeState.ONE
        else -> RepeatModeState.OFF
    }
}
