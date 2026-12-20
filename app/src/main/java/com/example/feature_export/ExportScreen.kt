package com.example.feature_export

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.design.SonoraSliderRow
import com.example.core.model.AspectRatioPreset
import com.example.core.model.ExportConfig
import com.example.core.model.ExportDurationPreset
import com.example.core.model.ExportDurationValidator
import com.example.core.model.ExportQuality
import com.example.core.model.ExportResolution
import com.example.core.model.StudioProjectConfig
import com.example.core.utils.SonoraFormatUtils

private val ExportAspectRatios = listOf(
    AspectRatioPreset.VERTICAL_9_16,
    AspectRatioPreset.SQUARE_1_1,
    AspectRatioPreset.LANDSCAPE_16_9
)

@Composable
fun ExportScreen(
    projectConfig: StudioProjectConfig,
    defaultResolution: ExportResolution,
    defaultQuality: ExportQuality,
    defaultFps: Int,
    defaultWatermark: Boolean,
    exportState: ExportUiState,
    onStartExport: (StudioProjectConfig, ExportConfig) -> Unit,
    onCancelExport: () -> Unit,
    onResetExport: () -> Unit,
    onPreviewVideo: (ExportUiState.Completed) -> Unit,
    onSaveToGallery: (ExportUiState.Completed) -> Unit,
    onShareVideo: (ExportUiState.Completed) -> Unit,
    onNavigateBack: () -> Unit
) {
    BackHandler(enabled = exportState !is ExportUiState.Exporting, onBack = onNavigateBack)

    val availableSongMs = remember(projectConfig.songDurationMs, projectConfig.audioStartMs) {
        if (projectConfig.songDurationMs > 0L) {
            (projectConfig.songDurationMs - projectConfig.audioStartMs).coerceAtLeast(1000L)
        } else 0L
    }

    var resolution by remember(defaultResolution) { mutableStateOf(defaultResolution) }
    var fps by remember(defaultFps) { mutableStateOf(defaultFps) }
    var aspectRatio by remember(projectConfig.aspectRatio) {
        mutableStateOf(
            if (projectConfig.aspectRatio in ExportAspectRatios) projectConfig.aspectRatio
            else AspectRatioPreset.VERTICAL_9_16
        )
    }
    var quality by remember(defaultQuality) { mutableStateOf(defaultQuality) }
    var audioVolume by remember(projectConfig.audioVolume) { mutableStateOf(projectConfig.audioVolume) }
    var includeWatermark by remember(defaultWatermark, projectConfig.includeWatermark) {
        mutableStateOf(projectConfig.includeWatermark || defaultWatermark)
    }

    // Default minimum export duration: 30 seconds
    var durationPreset by remember { mutableStateOf(ExportDurationPreset.SEC_30) }
    var customDurationMs by remember { mutableLongStateOf(30_000L) }

    val selectedDurationMs: Long = when (durationPreset) {
        ExportDurationPreset.SEC_30 -> 30_000L
        ExportDurationPreset.SEC_60 -> 60_000L
        ExportDurationPreset.SEC_90 -> 90_000L
        ExportDurationPreset.FULL_SONG -> if (availableSongMs > 0L) availableSongMs else 30_000L
        ExportDurationPreset.CUSTOM -> customDurationMs
    }

    val durationValidation = remember(selectedDurationMs, projectConfig.songDurationMs, projectConfig.audioStartMs) {
        ExportDurationValidator.validate(
            requestedMs = selectedDurationMs,
            songDurationMs = projectConfig.songDurationMs,
            audioStartMs = projectConfig.audioStartMs
        )
    }

    val (w, h) = aspectRatio.dimensions(resolution)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (exportState is ExportUiState.Exporting) onCancelExport()
                    onResetExport()
                    onNavigateBack()
                },
                modifier = Modifier.testTag("export_back_btn")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(Modifier.weight(1f)) {
                Text("Export Visualizer Video", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "MP4 • H.264 / AAC • ${w}x$h @ ${fps}fps • ${SonoraFormatUtils.formatDuration(selectedDurationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Export Live Status Card
        when (exportState) {
            is ExportUiState.Exporting -> {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Rendering ${(exportState.progress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        LinearProgressIndicator(
                            progress = { exportState.progress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp)
                        )
                        Text(
                            text = exportState.stageLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Frame ${exportState.renderedFrames} of ${exportState.totalFrames}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedButton(
                            onClick = onCancelExport,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("export_cancel_btn")
                        ) {
                            Text("Cancel Export")
                        }
                    }
                }
            }

            is ExportUiState.Completed -> {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Video Ready", style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            text = "${exportState.width}x${exportState.height} • ${exportState.fps}fps • ${SonoraFormatUtils.formatBytes(exportState.fileSizeBytes)}" +
                                if (exportState.galleryUri != null) "\nSaved to Gallery (Movies/SONORA)." else "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Ready to share to YouTube Shorts, Reels, TikTok, or WhatsApp Status via Android Share Sheet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onPreviewVideo(exportState) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_preview_btn")
                            ) {
                                Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Preview")
                            }
                            Button(
                                onClick = { onShareVideo(exportState) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_share_btn")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilledTonalButton(
                                enabled = exportState.galleryUri == null,
                                onClick = { onSaveToGallery(exportState) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_save_gallery_btn")
                            ) {
                                Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (exportState.galleryUri != null) "Saved in Gallery" else "Save to Gallery")
                            }
                            OutlinedButton(
                                onClick = onResetExport,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_again_btn")
                            ) {
                                Text("Export Again")
                            }
                        }
                    }
                }
            }

            is ExportUiState.Failed -> {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Export Failed", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                            Text(exportState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            ExportUiState.Cancelled -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Export cancelled. Adjust settings and try again anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            ExportUiState.Idle -> Unit
        }

        // Export Settings Form
        val controlsEnabled = exportState !is ExportUiState.Exporting
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Duration Options (30s, 60s, 90s, Full Song, Custom)
                Text("Video Duration", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ExportDurationPreset.entries) { preset ->
                        val enabled = preset != ExportDurationPreset.FULL_SONG || availableSongMs > 0L
                        FilterChip(
                            selected = durationPreset == preset,
                            enabled = controlsEnabled && enabled,
                            onClick = { durationPreset = preset },
                            label = {
                                Text(
                                    if (preset == ExportDurationPreset.FULL_SONG && availableSongMs > 0L) {
                                        "Full (${SonoraFormatUtils.formatDuration(availableSongMs)})"
                                    } else {
                                        preset.label
                                    }
                                )
                            },
                            modifier = Modifier.testTag("export_dur_${preset.key}")
                        )
                    }
                }

                if (durationPreset == ExportDurationPreset.CUSTOM) {
                    val maxCustomSec = if (availableSongMs > 0L) {
                        (availableSongMs / 1000L).coerceIn(10L, 300L).toFloat()
                    } else 180f
                    val minCustomSec = minOf(30f, maxCustomSec)
                    SonoraSliderRow(
                        label = "Custom Duration",
                        valueText = SonoraFormatUtils.formatDuration(customDurationMs),
                        value = (customDurationMs / 1000f).coerceIn(minCustomSec, maxCustomSec),
                        valueRange = minCustomSec..maxCustomSec,
                        onValueChange = { sec -> if (controlsEnabled) customDurationMs = sec.toLong() * 1000L }
                    )
                }

                // Short Song Warning — never silently repeat audio
                if (durationValidation.isSongShorterThanRequested && durationValidation.explanation != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth().testTag("export_short_song_warning")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Song Shorter Than Selected Duration",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Text(
                                text = durationValidation.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FilledTonalButton(
                                onClick = {
                                    customDurationMs = durationValidation.recommendedMs
                                    durationPreset = ExportDurationPreset.FULL_SONG
                                },
                                modifier = Modifier.testTag("export_use_available_duration_btn")
                            ) {
                                Text("Use Full Available Length (${SonoraFormatUtils.formatDuration(durationValidation.recommendedMs)})")
                            }
                        }
                    }
                }

                // Aspect Ratio (9:16, 1:1, 16:9)
                Text("Aspect Ratio", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportAspectRatios.forEach { ar ->
                        FilterChip(
                            selected = aspectRatio == ar,
                            onClick = { if (controlsEnabled) aspectRatio = ar },
                            label = { Text(ar.label) },
                            modifier = Modifier.testTag("export_ar_${ar.key}")
                        )
                    }
                }
                Text(
                    text = aspectRatio.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Resolution (720p / 1080p)
                Text("Resolution", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportResolution.entries.forEach { res ->
                        FilterChip(
                            selected = resolution == res,
                            onClick = { if (controlsEnabled) resolution = res },
                            label = { Text(res.label) },
                            modifier = Modifier.testTag("export_res_${res.key}")
                        )
                    }
                }

                // Frame Rate (30 FPS / 60 FPS)
                Text("Frame Rate", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 60).forEach { rate ->
                        FilterChip(
                            selected = fps == rate,
                            onClick = { if (controlsEnabled) fps = rate },
                            label = { Text("$rate FPS") },
                            modifier = Modifier.testTag("export_fps_$rate")
                        )
                    }
                }

                Text("Quality", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportQuality.entries.forEach { q ->
                        FilterChip(
                            selected = quality == q,
                            onClick = { if (controlsEnabled) quality = q },
                            label = { Text(q.label) }
                        )
                    }
                }

                SonoraSliderRow(
                    label = "Audio Volume",
                    valueText = "${(audioVolume * 100).toInt()}%",
                    value = audioVolume,
                    valueRange = 0f..1.5f,
                    onValueChange = { if (controlsEnabled) audioVolume = it }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Include SONORA Watermark", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Adds subtle corner brand mark to exported video",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = includeWatermark,
                        onCheckedChange = { if (controlsEnabled) includeWatermark = it }
                    )
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    enabled = controlsEnabled && !durationValidation.isSongShorterThanRequested,
                    onClick = {
                        onStartExport(
                            projectConfig,
                            ExportConfig(
                                resolution = resolution,
                                fps = fps,
                                aspectRatio = aspectRatio,
                                quality = quality,
                                audioVolume = audioVolume,
                                includeWatermark = includeWatermark,
                                durationMs = selectedDurationMs
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("export_start_btn")
                ) {
                    Icon(Icons.Rounded.MovieCreation, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Export MP4 (${w}x$h • ${SonoraFormatUtils.formatDuration(selectedDurationMs)})")
                }
            }
        }
    }
}
