package com.example.feature_visualizer

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.design.SonoraAlbumArt
import com.example.core.design.SonoraGlassCard
import com.example.core.design.SonoraSliderRow
import com.example.core.design.sonoraGlass
import com.example.core.model.AspectRatioPreset
import com.example.core.model.BackgroundMode
import com.example.core.model.BuiltInScene
import com.example.core.model.ImageMotionMode
import com.example.core.model.Song
import com.example.core.model.StudioProjectConfig
import com.example.core.utils.SonoraFormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private enum class VisualizerStepTab(val label: String) {
    PHOTO("1. Photo"),
    MUSIC("2. Music"),
    SPECTRUM("3. Spectrum"),
    TEXT("4. Text"),
    BACKDROP("Backdrop")
}

private val CoreAspectRatios = listOf(
    AspectRatioPreset.VERTICAL_9_16,
    AspectRatioPreset.SQUARE_1_1,
    AspectRatioPreset.LANDSCAPE_16_9
)

val StudioColorSwatches = listOf(
    0xFFFF2442L,
    0xFFFF6E82L,
    0xFF8B75FFL,
    0xFF38D4F5L,
    0xFF2ED997L,
    0xFFFFB74DL,
    0xFFE879F9L,
    0xFFFAF6F7L,
    0xFF060608L
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisualizerScreen(
    config: StudioProjectConfig,
    songs: List<Song>,
    isPreviewPlaying: Boolean,
    previewPositionMs: Long,
    onConfigChange: (StudioProjectConfig) -> Unit,
    onSelectSong: (Song) -> Unit,
    onImportAudioFile: () -> Unit,
    onTogglePreviewPlay: () -> Unit,
    onOpenExport: (StudioProjectConfig) -> Unit,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    val renderer = remember { StudioFrameRenderer(context) }
    val liveSpectrum by LiveAudioSpectrumBus.spectrum.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(VisualizerStepTab.PHOTO) }
    var showSongPicker by remember { mutableStateOf(false) }
    var assets by remember { mutableStateOf(StudioRenderAssets()) }
    var previewClockMs by remember { mutableLongStateOf(1600L) }

    // Activate real-time ExoPlayer PCM FFT analysis ONLY while VisualizerScreen is open
    DisposableEffect(Unit) {
        LiveAudioSpectrumBus.isAnalysisRequested = true
        onDispose {
            LiveAudioSpectrumBus.isAnalysisRequested = false
            assets.recycleAll()
        }
    }

    // Load bounded bitmaps off the main thread whenever image URIs change
    LaunchedEffect(config.photoUri, config.backgroundImageUri) {
        val loaded = withContext(Dispatchers.IO) {
            StudioBitmapLoader.loadAssets(context, config, maxEdgePx = 720)
        }
        val old = assets
        assets = loaded
        old.recycleAll()
    }

    // Continuous smooth clock so all 15 spectrum effects animate vividly even while choosing styles
    LaunchedEffect(Unit) {
        while (true) {
            delay(33L)
            previewClockMs += 33L
        }
    }

    // Replay text intro animations cleanly whenever preview playback starts
    LaunchedEffect(isPreviewPlaying) {
        if (isPreviewPlaying) {
            previewClockMs = 0L
        }
    }

    val activeSpectrum = remember(isPreviewPlaying, liveSpectrum, previewClockMs) {
        if (isPreviewPlaying && liveSpectrum.isLiveAudio) {
            liveSpectrum
        } else {
            SpectrumStyleRenderer.buildIdlePreviewSpectrum(previewClockMs)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            onConfigChange(config.copy(photoUri = uri.toString()))
        }
    }

    val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            onConfigChange(
                config.copy(
                    backgroundMode = BackgroundMode.CUSTOM_IMAGE,
                    backgroundImageUri = uri.toString()
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding())
    ) {
        // Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Music Visualizer", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = if (liveSpectrum.isLiveAudio && isPreviewPlaying) {
                        "Live FFT • ${config.visualizerStyle.label} • Bass ${(liveSpectrum.bass * 100).toInt()}%"
                    } else if (config.songTitle.isNotBlank()) {
                        "${config.visualizerStyle.label} • ${config.songTitle}"
                    } else {
                        "${config.visualizerStyle.label} • Preview Motion • Play for Live FFT"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = { onOpenExport(config) },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.testTag("viz_export_btn")
            ) {
                Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export MP4")
            }
        }

        // Live WYSIWYG Preview with direct drag-to-reposition text
        VisualizerPreview(
            renderer = renderer,
            config = config,
            spectrum = activeSpectrum,
            assets = assets,
            previewTimeMs = previewClockMs,
            isPreviewPlaying = isPreviewPlaying,
            onTogglePreviewPlay = onTogglePreviewPlay,
            onRepositionText = { xFrac, yFrac ->
                val updated = config.primaryTextLayer.copy(
                    posXFraction = xFrac,
                    posYFraction = yFrac
                )
                onConfigChange(config.withPrimaryTextLayer(updated))
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.46f)
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        // Clean 4-Step + Backdrop Tab Bar
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(VisualizerStepTab.entries) { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = { Text(tab.label) },
                    modifier = Modifier.testTag("viz_tab_${tab.name.lowercase()}")
                )
            }
        }

        // Frosted-Glass Step Controls Panel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.52f)
                .padding(horizontal = 12.dp)
                .sonoraGlass(
                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                    elevated = true
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    VisualizerStepTab.PHOTO -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("viz_pick_photo_btn")
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (config.photoUri == null) "Select Photo" else "Change Photo")
                            }
                            if (config.photoUri != null) {
                                OutlinedButton(onClick = { onConfigChange(config.copy(photoUri = null)) }) {
                                    Text("Remove")
                                }
                            }
                        }

                        Text("Crop & Corner Shape", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Circle" to 0.5f, "Rounded" to 0.18f, "Soft Box" to 0.08f, "Square" to 0.01f).forEach { (label, frac) ->
                                FilterChip(
                                    selected = kotlin.math.abs(config.photoCornerRadiusFraction - frac) < 0.04f,
                                    onClick = { onConfigChange(config.copy(photoCornerRadiusFraction = frac)) },
                                    label = { Text(label) }
                                )
                            }
                        }

                        SonoraSliderRow(
                            label = "Image Zoom / Scale",
                            valueText = "${(config.photoScale * 100).toInt()}%",
                            value = config.photoScale,
                            valueRange = 0.45f..1.65f,
                            onValueChange = { onConfigChange(config.copy(photoScale = it)) }
                        )
                        SonoraSliderRow(
                            label = "Rounded Corners",
                            valueText = "${(config.photoCornerRadiusFraction * 200).toInt()}%",
                            value = config.photoCornerRadiusFraction,
                            valueRange = 0f..0.5f,
                            onValueChange = { onConfigChange(config.copy(photoCornerRadiusFraction = it)) }
                        )
                        SonoraSliderRow(
                            label = "Image Position X",
                            valueText = "${(config.photoPosX * 100).toInt()}%",
                            value = config.photoPosX,
                            valueRange = 0.15f..0.85f,
                            onValueChange = { onConfigChange(config.copy(photoPosX = it)) }
                        )
                        SonoraSliderRow(
                            label = "Image Position Y",
                            valueText = "${(config.photoPosY * 100).toInt()}%",
                            value = config.photoPosY,
                            valueRange = 0.15f..0.85f,
                            onValueChange = { onConfigChange(config.copy(photoPosY = it)) }
                        )
                        SonoraSliderRow(
                            label = "Optional Border",
                            valueText = if (config.photoBorderWidthDp < 0.4f) "Off" else "${config.photoBorderWidthDp.toInt()} dp",
                            value = config.photoBorderWidthDp,
                            valueRange = 0f..8f,
                            onValueChange = { onConfigChange(config.copy(photoBorderWidthDp = it)) }
                        )
                        SonoraSliderRow(
                            label = "Optional Glow",
                            valueText = "${(config.photoGlowIntensity * 100).toInt()}%",
                            value = config.photoGlowIntensity,
                            valueRange = 0f..1.2f,
                            onValueChange = { onConfigChange(config.copy(photoGlowIntensity = it)) }
                        )
                    }

                    VisualizerStepTab.MUSIC -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilledTonalButton(
                                onClick = { showSongPicker = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("viz_pick_song_btn")
                            ) {
                                Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (config.songTitle.isBlank()) "Choose from Library" else "Change Song")
                            }
                            OutlinedButton(
                                onClick = onImportAudioFile,
                                modifier = Modifier.testTag("viz_import_audio_btn")
                            ) {
                                Text("Import File")
                            }
                        }

                        if (config.songTitle.isNotBlank()) {
                            SonoraGlassCard(
                                cornerRadius = 14.dp,
                                accentTint = true
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = config.songTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${config.songArtist} • ${SonoraFormatUtils.formatDuration(config.songDurationMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Select a track from your local Music Library or import any MP3, M4A, FLAC, WAV, or OGG file.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (config.songDurationMs > 5000L) {
                            SonoraSliderRow(
                                label = "Audio Start Position",
                                valueText = SonoraFormatUtils.formatDuration(config.audioStartMs),
                                value = config.audioStartMs.toFloat(),
                                valueRange = 0f..(config.songDurationMs - 5000L).coerceAtLeast(1000L).toFloat(),
                                onValueChange = { start -> onConfigChange(config.copy(audioStartMs = start.toLong())) }
                            )
                        }

                        Text("Beat-Reactive Photo Motion", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ImageMotionMode.entries) { mode ->
                                FilterChip(
                                    selected = config.imageMotionMode == mode,
                                    onClick = { onConfigChange(config.copy(imageMotionMode = mode)) },
                                    label = { Text(mode.label) }
                                )
                            }
                        }
                        SonoraSliderRow(
                            label = "Bounce Intensity",
                            valueText = "${(config.bounceIntensity * 100).toInt()}%",
                            value = config.bounceIntensity,
                            valueRange = 0f..1.2f,
                            onValueChange = { onConfigChange(config.copy(bounceIntensity = it)) }
                        )
                        SonoraSliderRow(
                            label = "Bass Sensitivity",
                            valueText = "${(config.bassSensitivity * 100).toInt()}%",
                            value = config.bassSensitivity,
                            valueRange = 0.2f..1.5f,
                            onValueChange = { onConfigChange(config.copy(bassSensitivity = it)) }
                        )
                    }

                    VisualizerStepTab.SPECTRUM -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Enable Audio Spectrum", style = MaterialTheme.typography.titleSmall)
                            Switch(
                                checked = config.spectrumEnabled,
                                onCheckedChange = { onConfigChange(config.copy(spectrumEnabled = it)) }
                            )
                        }

                        SpectrumStylePicker(
                            selectedStyle = config.visualizerStyle,
                            primaryColorArgb = config.spectrumColorArgb,
                            secondaryColorArgb = config.spectrumSecondaryColorArgb,
                            onSelectStyle = { style ->
                                onConfigChange(config.copy(visualizerStyle = style, spectrumEnabled = true))
                            },
                            onSelectDualPalette = { primary, secondary ->
                                onConfigChange(
                                    config.copy(
                                        spectrumColorArgb = primary,
                                        spectrumSecondaryColorArgb = secondary,
                                        photoBorderColorArgb = primary
                                    )
                                )
                            }
                        )

                        Text("Custom Primary Accent", style = MaterialTheme.typography.labelLarge)
                        ColorSwatchRow(
                            selectedArgb = config.spectrumColorArgb,
                            onSelect = { argb ->
                                onConfigChange(config.copy(spectrumColorArgb = argb, photoBorderColorArgb = argb))
                            }
                        )

                        Text("Custom Secondary Glow", style = MaterialTheme.typography.labelLarge)
                        ColorSwatchRow(
                            selectedArgb = config.spectrumSecondaryColorArgb,
                            onSelect = { argb ->
                                onConfigChange(config.copy(spectrumSecondaryColorArgb = argb))
                            }
                        )

                        SonoraSliderRow(
                            label = "Spectrum Height",
                            valueText = "${(config.spectrumHeight * 100).toInt()}%",
                            value = config.spectrumHeight,
                            valueRange = 0.25f..1.4f,
                            onValueChange = { onConfigChange(config.copy(spectrumHeight = it)) }
                        )
                        SonoraSliderRow(
                            label = "Spectrum Thickness",
                            valueText = "${(config.spectrumThickness * 100).toInt()}%",
                            value = config.spectrumThickness,
                            valueRange = 0.1f..1.2f,
                            onValueChange = { onConfigChange(config.copy(spectrumThickness = it)) }
                        )
                        if (!config.visualizerStyle.isRadial) {
                            SonoraSliderRow(
                                label = "Spectrum Position Y",
                                valueText = "${(config.spectrumPosY * 100).toInt()}%",
                                value = config.spectrumPosY,
                                valueRange = 0.2f..0.9f,
                                onValueChange = { onConfigChange(config.copy(spectrumPosY = it)) }
                            )
                        }
                    }

                    VisualizerStepTab.TEXT -> {
                        TextOverlayEditor(
                            layer = config.primaryTextLayer,
                            onLayerChange = { updatedLayer ->
                                onConfigChange(config.withPrimaryTextLayer(updatedLayer))
                            },
                            onPreviewAnimationTrigger = {
                                previewClockMs = 600L
                            }
                        )
                    }

                    VisualizerStepTab.BACKDROP -> {
                        Text("Video Aspect Ratio", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CoreAspectRatios.forEach { ar ->
                                FilterChip(
                                    selected = config.aspectRatio == ar,
                                    onClick = { onConfigChange(config.copy(aspectRatio = ar)) },
                                    label = { Text(ar.label) }
                                )
                            }
                        }

                        Text("Background Style", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(BackgroundMode.entries) { mode ->
                                FilterChip(
                                    selected = config.backgroundMode == mode,
                                    onClick = {
                                        if (mode == BackgroundMode.CUSTOM_IMAGE && config.backgroundImageUri == null) {
                                            bgPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        } else {
                                            onConfigChange(config.copy(backgroundMode = mode))
                                        }
                                    },
                                    label = { Text(mode.label) }
                                )
                            }
                        }

                        if (config.backgroundMode == BackgroundMode.BUILT_IN_SCENE) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(BuiltInScene.entries) { scene ->
                                    FilterChip(
                                        selected = config.builtInScene == scene,
                                        onClick = { onConfigChange(config.copy(builtInScene = scene)) },
                                        label = { Text(scene.label) }
                                    )
                                }
                            }
                        }

                        if (config.backgroundMode == BackgroundMode.CUSTOM_IMAGE) {
                            FilledTonalButton(onClick = {
                                bgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }) {
                                Text("Choose Background Image")
                            }
                        }

                        if (config.backgroundMode == BackgroundMode.SOLID || config.backgroundMode == BackgroundMode.GRADIENT) {
                            Text("Background Color", style = MaterialTheme.typography.labelLarge)
                            ColorSwatchRow(
                                selectedArgb = config.backgroundColorArgb,
                                onSelect = { onConfigChange(config.copy(backgroundColorArgb = it)) }
                            )
                        }

                        SonoraSliderRow(
                            label = "Background Dim Overlay",
                            valueText = "${(config.backgroundOverlayAlpha * 100).toInt()}%",
                            value = config.backgroundOverlayAlpha,
                            valueRange = 0f..0.8f,
                            onValueChange = { onConfigChange(config.copy(backgroundOverlayAlpha = it)) }
                        )
                    }
                }
            }
        }
    }

    if (showSongPicker) {
        ModalBottomSheet(onDismissRequest = { showSongPicker = false }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Select Local Music", style = MaterialTheme.typography.titleLarge)
                    FilledTonalButton(onClick = { showSongPicker = false; onImportAudioFile() }) {
                        Text("Import File")
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (songs.isEmpty()) {
                    Text(
                        "No scanned songs found. Tap Import File above to select any local MP3, M4A, FLAC, or WAV audio file.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(Modifier.height(380.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(songs, key = { it.id }) { song ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectSong(song)
                                        showSongPicker = false
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SonoraAlbumArt(song.artworkUri, song.title, cornerRadius = 8.dp, modifier = Modifier.size(44.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(song.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${song.artist} • ${SonoraFormatUtils.formatDuration(song.durationMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ColorSwatchRow(
    selectedArgb: Long,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(StudioColorSwatches) { argb ->
            val selected = argb == selectedArgb
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable { onSelect(argb) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(if (selected) 34.dp else 28.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                            shape = CircleShape
                        )
                )
            }
        }
    }
}
