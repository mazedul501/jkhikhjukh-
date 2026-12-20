package com.example.feature_player

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.SonoraApplication
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Reliable Media3 MediaSessionService handling:
 * - Background playback with foreground notification
 * - Lock screen & Bluetooth AVRCP media controls
 * - Audio focus & incoming phone call ducking/pausing
 * - Headphone/Bluetooth disconnect auto-pause (AUDIO_BECOMING_NOISY)
 * - Hardware audio effects attachment & live PCM FFT audio tapping
 * - Media playback resumption from Room SavedQueue
 */
@OptIn(UnstableApi::class)
class SonoraPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val app = application as? SonoraApplication
        val audioTapProcessor = SonoraAudioTapProcessor()

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setAudioProcessors(arrayOf(audioTapProcessor))
                    .setEnableFloatOutput(false) // Ensure PCM 16-bit for AudioTapProcessor & balance
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .build()
            }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                app?.audioEffectsManager?.attachToSession(audioSessionId)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    app?.audioEffectsManager?.attachToSession(player.audioSessionId)
                }
            }
        })

        app?.audioEffectsManager?.attachToSession(player.audioSessionId)
        exoPlayer = player

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(object : MediaSession.Callback {
                override fun onPlaybackResumption(
                    mediaSession: MediaSession,
                    controller: MediaSession.ControllerInfo
                ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
                    val future = com.google.common.util.concurrent.SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
                    serviceScope.launch {
                        val result = runCatching {
                            val savedQueue = app?.database?.savedQueueDao()?.getSavedQueue().orEmpty()
                            val settings = app?.settingsRepository?.settingsFlow?.first()
                            val items = savedQueue.map { entity ->
                                MediaItem.Builder()
                                    .setMediaId(entity.songId.toString())
                                    .setUri(Uri.parse(entity.songUri))
                                    .setMediaMetadata(
                                        MediaMetadata.Builder()
                                            .setTitle(entity.title)
                                            .setArtist(entity.artist)
                                            .setAlbumTitle(entity.album)
                                            .setArtworkUri(entity.artworkUri?.let(Uri::parse))
                                            .build()
                                    )
                                    .build()
                            }
                            val startIndex = savedQueue.indexOfFirst { it.songId == settings?.lastPlayedSongId }
                                .coerceAtLeast(0)
                            val startPos = settings?.lastPlayedPositionMs ?: 0L
                            MediaSession.MediaItemsWithStartPosition(items, startIndex, startPos)
                        }.getOrElse {
                            MediaSession.MediaItemsWithStartPosition(emptyList(), 0, 0L)
                        }
                        future.set(result)
                    }
                    return future
                }
            })
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        exoPlayer = null
        super.onDestroy()
    }
}
