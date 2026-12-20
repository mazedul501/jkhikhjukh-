package com.example.feature_settings

import android.os.Build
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.core.datastore.SonoraSettings
import com.example.core.design.SonoraGlassCard
import com.example.core.design.SonoraSliderRow
import com.example.core.model.AspectRatioPreset
import com.example.core.model.ExportQuality
import com.example.core.model.ExportResolution
import com.example.core.model.ImageMotionMode
import com.example.core.model.VisualizerStyle
import com.example.core.utils.SonoraFormatUtils
import com.example.ui.theme.LocalSonoraIsDark
import com.example.ui.theme.SonoraAccentPresets
import com.example.ui.theme.StudioFont
import com.example.ui.theme.ThemeMode
import java.io.File
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: SonoraSettings,
    contentPadding: PaddingValues,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentChange: (String) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onOpenEqualizer: () -> Unit,
    onExcludeShortChange: (Int) -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    onGaplessChange: (Boolean) -> Unit,
    onSleepDefaultChange: (Int) -> Unit,
    onRescanLibrary: () -> Unit,
    onDefaultVizStyleChange: (VisualizerStyle) -> Unit,
    onDefaultImageMotionChange: (ImageMotionMode) -> Unit,
    onDefaultResolutionChange: (ExportResolution) -> Unit,
    onDefaultAspectRatioChange: (AspectRatioPreset) -> Unit,
    onDefaultQualityChange: (ExportQuality) -> Unit,
    onDefaultFpsChange: (Int) -> Unit,
    onDefaultWatermarkChange: (Boolean) -> Unit,
    onDefaultFontChange: (String) -> Unit
) {
    val context = LocalContext.current

    var cacheBytes by remember { mutableLongStateOf(SonoraFormatUtils.directorySize(context.cacheDir)) }
    var exportsBytes by remember { mutableLongStateOf(SonoraFormatUtils.directorySize(File(context.filesDir, "exports"))) }
    var showLicensesDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .verticalScroll(rememberScrollState())
            .padding(
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 28.dp
            )
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("settings_title")
        )

        // APPEARANCE
        SettingsCard(title = "Appearance") {
            Text("Theme Mode", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { onThemeModeChange(mode) },
                        label = { Text(mode.label) },
                        modifier = Modifier.testTag("theme_mode_${mode.key}")
                    )
                }
            }

            Text("Accent Color", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(SonoraAccentPresets) { preset ->
                    val selected = settings.accentId == preset.id
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable { onAccentChange(preset.id) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (selected) 34.dp else 28.dp)
                                .clip(CircleShape)
                                .background(preset.primaryDark)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Dynamic Wallpaper Color", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Follow Material You palette on Android 12+",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = settings.useDynamicColor, onCheckedChange = onDynamicColorChange)
                }
            }
        }

        // MUSIC
        SettingsCard(title = "Music & Playback") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(onClick = onOpenEqualizer, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Equalizer, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Equalizer & DSP")
                }
                OutlinedButton(onClick = onRescanLibrary, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Rescan Audio")
                }
            }

            SonoraSliderRow(
                label = "Exclude Short Audio Files",
                valueText = if (settings.excludeShortUnderSec == 0) "Off" else "< ${settings.excludeShortUnderSec}s",
                value = settings.excludeShortUnderSec.toFloat(),
                valueRange = 0f..60f,
                onValueChange = { onExcludeShortChange(it.roundToInt()) }
            )

            SonoraSliderRow(
                label = "Crossfade Duration",
                valueText = if (settings.crossfadeSeconds == 0) "Off" else "${settings.crossfadeSeconds}s",
                value = settings.crossfadeSeconds.toFloat(),
                valueRange = 0f..12f,
                steps = 11,
                onValueChange = { onCrossfadeChange(it.roundToInt()) }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Gapless Playback", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = settings.gaplessEnabled, onCheckedChange = onGaplessChange)
            }

            Text("Default Sleep Timer", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 45, 60).forEach { min ->
                    FilterChip(
                        selected = settings.sleepTimerDefaultMin == min,
                        onClick = { onSleepDefaultChange(min) },
                        label = { Text("${min}m") }
                    )
                }
            }
        }

        // VISUALIZER & EXPORT DEFAULTS
        SettingsCard(title = "Visualizer & Export Defaults") {
            Text("Default Spectrum Style", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VisualizerStyle.entries) { style ->
                    FilterChip(
                        selected = settings.defaultVisualizerStyle == style,
                        onClick = { onDefaultVizStyleChange(style) },
                        label = { Text(style.label) }
                    )
                }
            }
            Text("Default Photo Animation", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ImageMotionMode.entries) { mode ->
                    FilterChip(
                        selected = settings.defaultImageMotion == mode,
                        onClick = { onDefaultImageMotionChange(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }
            Text("Default Aspect Ratio", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    AspectRatioPreset.VERTICAL_9_16,
                    AspectRatioPreset.SQUARE_1_1,
                    AspectRatioPreset.LANDSCAPE_16_9
                ).forEach { ar ->
                    FilterChip(
                        selected = settings.defaultAspectRatio == ar,
                        onClick = { onDefaultAspectRatioChange(ar) },
                        label = { Text(ar.label) }
                    )
                }
            }
            Text("Default Export Resolution", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExportResolution.entries.forEach { res ->
                    FilterChip(
                        selected = settings.defaultExportResolution == res,
                        onClick = { onDefaultResolutionChange(res) },
                        label = { Text(res.label) }
                    )
                }
            }
            Text("Default Quality & Frame Rate", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExportQuality.entries.forEach { q ->
                    FilterChip(
                        selected = settings.defaultExportQuality == q,
                        onClick = { onDefaultQualityChange(q) },
                        label = { Text(q.label) }
                    )
                }
                listOf(30, 60).forEach { rate ->
                    FilterChip(
                        selected = settings.defaultFps == rate,
                        onClick = { onDefaultFpsChange(rate) },
                        label = { Text("${rate}fps") }
                    )
                }
            }
            Text("Default Overlay Font", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StudioFont.entries) { font ->
                    FilterChip(
                        selected = settings.defaultFontKey == font.key,
                        onClick = { onDefaultFontChange(font.key) },
                        label = { Text(font.displayName) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Include Watermark by Default", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = settings.defaultWatermark, onCheckedChange = onDefaultWatermarkChange)
            }
        }

        // STORAGE
        SettingsCard(title = "Storage & Cache") {
            Text(
                text = "Temporary Cache: ${SonoraFormatUtils.formatBytes(cacheBytes)}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "App Export Staging: ${SonoraFormatUtils.formatBytes(exportsBytes)}",
                style = MaterialTheme.typography.bodyMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                        cacheBytes = SonoraFormatUtils.directorySize(context.cacheDir)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear Temp")
                }
                OutlinedButton(
                    onClick = {
                        File(context.filesDir, "exports").listFiles()?.forEach { it.deleteRecursively() }
                        exportsBytes = SonoraFormatUtils.directorySize(File(context.filesDir, "exports"))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Clear Staging")
                }
            }
        }

        // ABOUT
        SettingsCard(title = "About SONORA") {
            Text("SONORA — Music. Feel. Create.", style = MaterialTheme.typography.titleMedium)
            Text(
                "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • 100% Offline Native Android",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = { showPrivacyDialog = true }) { Text("Privacy Policy") }
                TextButton(onClick = { showLicensesDialog = true }) { Text("Open Source Licenses") }
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Offline-First Privacy") },
            text = {
                Text(
                    "SONORA processes all audio playback, FFT spectrum analysis, image compositing, " +
                        "and MP4 video encoding locally on your device. No internet permission is requested, " +
                        "no microphone access is used, and no photos, songs, or projects are ever uploaded."
                )
            },
            confirmButton = { TextButton(onClick = { showPrivacyDialog = false }) { Text("Got It") } }
        )
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = { Text("Open Source Licenses") },
            text = {
                Text(
                    "• AndroidX Jetpack Compose, Media3 ExoPlayer, Room, DataStore, Navigation, Palette, SplashScreen (Apache 2.0)\n" +
                        "• Coil Image Loader (Apache 2.0)\n" +
                        "• Bundled Fonts: Outfit, Plus Jakarta Sans, Hind Siliguri, Noto Sans Bengali, Playfair Display, JetBrains Mono (SIL Open Font License 1.1)"
                )
            },
            confirmButton = { TextButton(onClick = { showLicensesDialog = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    SonoraGlassCard(
        cornerRadius = 22.dp,
        elevated = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (LocalSonoraIsDark.current) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}
