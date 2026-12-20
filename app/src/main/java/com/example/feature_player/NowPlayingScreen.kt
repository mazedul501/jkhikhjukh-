package com.example.feature_player

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.design.SonoraAlbumArt
import com.example.core.design.sonoraGlass
import com.example.core.model.RepeatModeState
import com.example.core.model.Song
import com.example.core.utils.SonoraFormatUtils
import com.example.feature_lyrics.LrcParser
import com.example.feature_lyrics.LyricsRepository
import com.example.ui.theme.LocalSonoraIsDark
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    lyricsRepository: LyricsRepository,
    onNavigateBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onJumpQueueIndex: (Int) -> Unit,
    onRemoveQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenInVisualizer: (Song) -> Unit
) {
    BackHandler(onBack = onNavigateBack)
    val song = playbackState.currentSong
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showQueueSheet by remember { mutableStateOf(false) }
    var showLyricsSheet by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragSeekFraction by remember { mutableFloatStateOf(0f) }

    val vibrantColor = Color(playbackState.artworkVibrantArgb)
    val darkBackdrop = Color(playbackState.artworkDarkMutedArgb)

    val artScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1.0f else 0.91f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "art_scale"
    )

    val lyricsRaw by remember(song?.id) {
        if (song != null) lyricsRepository.observeLyricsRaw(song.id)
        else kotlinx.coroutines.flow.flowOf("")
    }.collectAsStateWithLifecycle(initialValue = "")

    val primaryColor = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        // Subtle blurred album artwork backdrop
        if (song?.artworkUri != null) {
            AsyncImage(
                model = song.artworkUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(54.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                    .alpha(0.28f)
            )
        }
        val isDark = LocalSonoraIsDark.current
        // Atmospheric obsidian & crimson radial + vertical scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = if (isDark) 0.14f else 0.08f),
                                darkBackdrop.copy(alpha = if (isDark) 0.56f else 0.12f),
                                bgColor.copy(alpha = 0.97f)
                            )
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = if (isDark) 0.24f else 0.12f),
                                vibrantColor.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.31f),
                            radius = size.width * 0.70f
                        ),
                        radius = size.width * 0.70f,
                        center = Offset(size.width * 0.5f, size.height * 0.31f)
                    )
                }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with frosted glass circular buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.testTag("now_playing_back_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .sonoraGlass(shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Minimize player",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDark) MaterialTheme.colorScheme.secondary else primaryColor
                    )
                    Text(
                        text = song?.album ?: "SONORA",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { if (song != null) onOpenInVisualizer(song) },
                    modifier = Modifier.testTag("now_playing_visualize_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .sonoraGlass(shape = CircleShape, accentTint = true, elevated = true),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Open in Visualizer",
                            tint = if (isDark) Color.White else primaryColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Large Glass-Framed Album Artwork with luminous crimson halo
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .aspectRatio(1f)
                    .scale(artScale)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = if (playbackState.isPlaying) 0.42f else 0.22f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = size.width * 0.62f
                            ),
                            radius = size.width * 0.62f
                        )
                    }
                    .sonoraGlass(shape = RoundedCornerShape(30.dp), accentTint = true, elevated = true)
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = song?.artworkUri,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "artwork_transition"
                ) { artUri ->
                    SonoraAlbumArt(
                        artworkUri = artUri,
                        contentDescription = song?.title ?: "Album artwork",
                        cornerRadius = 24.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // Song title, artist, favorite heart
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song?.title ?: "No Track Selected",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = song?.artist ?: "Select music from your library",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (song != null) {
                    IconButton(
                        onClick = { onToggleFavorite(song.id) },
                        modifier = Modifier.testTag("now_playing_favorite_btn")
                    ) {
                        Icon(
                            imageVector = if (song.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Toggle favorite",
                            tint = if (song.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (playbackState.playbackError != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = playbackState.playbackError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Seek Bar & Timecodes
            val durationMs = playbackState.durationMs.coerceAtLeast(1L)
            val currentFraction = if (isDraggingSeek) dragSeekFraction else {
                (playbackState.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            }
            Slider(
                value = currentFraction,
                onValueChange = { frac ->
                    isDraggingSeek = true
                    dragSeekFraction = frac
                },
                onValueChangeFinished = {
                    onSeekTo((dragSeekFraction * durationMs).toLong())
                    isDraggingSeek = false
                },
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("now_playing_seek_bar")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val displayedPos = if (isDraggingSeek) (dragSeekFraction * durationMs).toLong() else playbackState.positionMs
                Text(
                    text = SonoraFormatUtils.formatDuration(displayedPos),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = SonoraFormatUtils.formatDuration(playbackState.durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(18.dp))

            // Primary transport controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleShuffle,
                    modifier = Modifier.testTag("now_playing_shuffle_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playbackState.shuffleEnabled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onSkipPrevious,
                    modifier = Modifier.testTag("now_playing_prev_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous track",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = 0.50f),
                                    Color.Transparent
                                ),
                                radius = size.width * 0.78f
                            ),
                            radius = size.width * 0.78f
                        )
                    }
                ) {
                    FilledIconButton(
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = primaryColor,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("now_playing_play_pause_btn")
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier.testTag("now_playing_next_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(34.dp)
                    )
                }
                IconButton(
                    onClick = onCycleRepeat,
                    modifier = Modifier.testTag("now_playing_repeat_btn")
                ) {
                    Icon(
                        imageVector = if (playbackState.repeatMode == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = playbackState.repeatMode.label,
                        tint = if (playbackState.repeatMode != RepeatModeState.OFF) primaryColor
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // Utility action strip: Frosted Glass Dock (Queue, Lyrics, EQ, Sleep Timer, Speed)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .sonoraGlass(shape = RoundedCornerShape(22.dp), elevated = true)
                    .padding(vertical = 6.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { showQueueSheet = true },
                    modifier = Modifier.testTag("now_playing_queue_btn")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "Play queue",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = { showLyricsSheet = true },
                    modifier = Modifier.testTag("now_playing_lyrics_btn")
                ) {
                    Icon(
                        Icons.Rounded.Lyrics,
                        contentDescription = "Lyrics",
                        tint = if (lyricsRaw.isNotBlank()) primaryColor
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                    )
                }
                IconButton(
                    onClick = onOpenEqualizer,
                    modifier = Modifier.testTag("now_playing_eq_btn")
                ) {
                    Icon(
                        Icons.Rounded.Equalizer,
                        contentDescription = "Audio effects",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = { showSleepDialog = true },
                    modifier = Modifier.testTag("now_playing_sleep_btn")
                ) {
                    Icon(
                        Icons.Rounded.Bedtime,
                        contentDescription = "Sleep timer",
                        tint = if (playbackState.sleepTimerRemainingSec != null) primaryColor
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                    )
                }
                IconButton(
                    onClick = { showSpeedDialog = true },
                    modifier = Modifier.testTag("now_playing_speed_btn")
                ) {
                    Icon(
                        Icons.Rounded.Speed,
                        contentDescription = "Playback speed",
                        tint = if (playbackState.playbackSpeed != 1.0f) primaryColor
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                    )
                }
            }

            if (playbackState.sleepTimerRemainingSec != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Sleep Timer: ${SonoraFormatUtils.formatDuration(playbackState.sleepTimerRemainingSec * 1000L)} remaining",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    // Queue Sheet
    if (showQueueSheet) {
        ModalBottomSheet(onDismissRequest = { showQueueSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Text("Up Next (${playbackState.queue.size})", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier.height(380.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    itemsIndexed(playbackState.queue, key = { idx, s -> "${s.id}_$idx" }) { index, item ->
                        val isCurrent = index == playbackState.currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                    else Color.Transparent
                                )
                                .clickable { onJumpQueueIndex(index) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SonoraAlbumArt(
                                artworkUri = item.artworkUri,
                                contentDescription = item.title,
                                cornerRadius = 8.dp,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (index > 0) {
                                IconButton(onClick = { onMoveQueueItem(index, index - 1) }) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                }
                            }
                            if (index < playbackState.queue.lastIndex) {
                                IconButton(onClick = { onMoveQueueItem(index, index + 1) }) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = { onRemoveQueueIndex(index) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove from queue", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Synchronized LRC Lyrics Sheet + Manual Editor & Import
    if (showLyricsSheet && song != null) {
        var editingLyrics by remember { mutableStateOf(false) }
        var draftText by remember(lyricsRaw) { mutableStateOf(lyricsRaw) }
        val parsedLines = remember(lyricsRaw) { LrcParser.parse(lyricsRaw) }
        val activeIdx = remember(parsedLines, playbackState.positionMs) {
            LrcParser.activeLineIndex(parsedLines, playbackState.positionMs)
        }
        val listState = rememberLazyListState()

        val lrcPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()?.let { content ->
                    draftText = content
                    scope.launch { lyricsRepository.saveLyrics(song.id, content) }
                    editingLyrics = false
                }
            }
        }

        LaunchedEffect(activeIdx) {
            if (activeIdx >= 0 && !editingLyrics) {
                listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
            }
        }

        ModalBottomSheet(onDismissRequest = { showLyricsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Synchronized Lyrics", style = MaterialTheme.typography.titleLarge)
                    Row {
                        IconButton(onClick = { lrcPicker.launch(arrayOf("text/*", "application/octet-stream")) }) {
                            Icon(Icons.Rounded.FileOpen, contentDescription = "Import LRC file")
                        }
                        IconButton(onClick = { editingLyrics = !editingLyrics }) {
                            Icon(
                                if (editingLyrics) Icons.Rounded.Close else Icons.Rounded.Edit,
                                contentDescription = "Edit lyrics"
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (editingLyrics) {
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { draftText = it },
                        label = { Text("Paste LRC ([00:12.50] Line) or plain lyrics") },
                        modifier = Modifier.fillMaxWidth().height(240.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { editingLyrics = false }) { Text("Cancel") }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(onClick = {
                            scope.launch {
                                lyricsRepository.saveLyrics(song.id, draftText)
                                editingLyrics = false
                            }
                        }) { Text("Save Lyrics") }
                    }
                } else if (parsedLines.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "No lyrics saved for this track yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = { lrcPicker.launch(arrayOf("text/*", "*/*")) }) {
                                Text("Import .LRC")
                            }
                            OutlinedButton(onClick = { editingLyrics = true }) {
                                Text("Write Lyrics")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(parsedLines) { idx, line ->
                            val isActive = idx == activeIdx
                            Text(
                                text = line.text,
                                style = if (isActive) MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                else MaterialTheme.typography.bodyLarge,
                                color = if (isActive) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSeekTo(line.timestampMs) }
                                    .padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Sleep Timer Dialog
    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            title = { Text("Sleep Timer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Smoothly fade out and pause playback after:")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 15, 30).forEach { min ->
                            FilterChip(
                                selected = false,
                                onClick = { onStartSleepTimer(min); showSleepDialog = false },
                                label = { Text("${min}m") }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(45, 60, 90).forEach { min ->
                            FilterChip(
                                selected = false,
                                onClick = { onStartSleepTimer(min); showSleepDialog = false },
                                label = { Text("${min}m") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (playbackState.sleepTimerRemainingSec != null) {
                    TextButton(onClick = { onCancelSleepTimer(); showSleepDialog = false }) {
                        Text("Turn Off")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showSleepDialog = false }) { Text("Close") }
            }
        )
    }

    // Playback Speed Dialog
    if (showSpeedDialog) {
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Playback Speed (${String.format("%.2fx", playbackState.playbackSpeed)})") },
            text = {
                Column {
                    Slider(
                        value = playbackState.playbackSpeed,
                        onValueChange = { onSetSpeed(it) },
                        valueRange = 0.5f..2.0f,
                        steps = 14
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { preset ->
                            FilterChip(
                                selected = kotlin.math.abs(playbackState.playbackSpeed - preset) < 0.03f,
                                onClick = { onSetSpeed(preset) },
                                label = { Text("${preset}x") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) { Text("Done") }
            }
        )
    }
}
