package com.example.feature_equalizer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.example.core.design.SonoraGlassCard
import com.example.core.design.SonoraSliderRow
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(
    state: AudioEffectsState,
    playbackSpeed: Float,
    crossfadeSeconds: Int,
    gaplessEnabled: Boolean,
    onNavigateBack: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onApplyPreset: (EqPreset) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onStereoBalanceChange: (Float) -> Unit,
    onVolumeNormalizationChange: (Boolean) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    onGaplessChange: (Boolean) -> Unit
) {
    BackHandler(onBack = onNavigateBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.testTag("eq_back_btn")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(Modifier.weight(1f)) {
                Text("Audio Effects", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = if (state.isEqualizerSupported) {
                        "10-Band DSP (${state.hardwareBandCount} hardware bands)"
                    } else {
                        "Start playback to bind device DSP session"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { onApplyPreset(AudioEffectsManager.Presets.first()) }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset Flat")
            }
            Switch(
                checked = state.isEqualizerEnabled,
                onCheckedChange = onToggleEnabled,
                modifier = Modifier.testTag("eq_master_switch")
            )
        }

        if (state.statusNotice != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = state.statusNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Presets Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AudioEffectsManager.Presets) { preset ->
                FilterChip(
                    selected = state.selectedPresetName == preset.name,
                    onClick = { onApplyPreset(preset) },
                    label = { Text(preset.name) },
                    modifier = Modifier.testTag("eq_preset_${preset.name.lowercase().replace(" ", "_")}")
                )
            }
        }

        // 10-Band Equalizer Deck
        SonoraGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            cornerRadius = 22.dp,
            accentTint = true,
            elevated = true
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                state.bandLabels.forEachIndexed { idx, label ->
                    val db = state.bandLevelsDb.getOrElse(idx) { 0f }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "${if (db >= 0f) "+" else ""}${db.roundToInt()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        Slider(
                            value = db,
                            onValueChange = { onBandChange(idx, it) },
                            valueRange = -12f..12f,
                            enabled = state.isEqualizerEnabled,
                            modifier = Modifier
                                .graphicsLayer {
                                    rotationZ = 270f
                                    transformOrigin = TransformOrigin(0f, 0f)
                                }
                                .layout { measurable, constraints ->
                                    val placeable = measurable.measure(
                                        Constraints(
                                            minWidth = constraints.minHeight,
                                            maxWidth = constraints.maxHeight,
                                            minHeight = constraints.minWidth,
                                            maxHeight = constraints.maxWidth
                                        )
                                    )
                                    layout(placeable.height, placeable.width) {
                                        placeable.place(-placeable.width, 0)
                                    }
                                }
                                .width(150.dp)
                                .height(32.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Spatial & Dynamics Controls
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Sound Enhancement", style = MaterialTheme.typography.titleMedium)

                SonoraSliderRow(
                    label = if (state.isBassBoostSupported) "Bass Booster" else "Bass Booster (Device Unsupported)",
                    valueText = "${(state.bassBoostStrength / 10)}%",
                    value = state.bassBoostStrength.toFloat(),
                    valueRange = 0f..1000f,
                    onValueChange = { onBassBoostChange(it.roundToInt()) }
                )

                SonoraSliderRow(
                    label = if (state.isVirtualizerSupported) "3D Virtualizer" else "3D Virtualizer (Device Unsupported)",
                    valueText = "${(state.virtualizerStrength / 10)}%",
                    value = state.virtualizerStrength.toFloat(),
                    valueRange = 0f..1000f,
                    onValueChange = { onVirtualizerChange(it.roundToInt()) }
                )

                val balLabel = when {
                    state.stereoBalance < -0.05f -> "L ${(-state.stereoBalance * 100).roundToInt()}%"
                    state.stereoBalance > 0.05f -> "R ${(state.stereoBalance * 100).roundToInt()}%"
                    else -> "Center"
                }
                SonoraSliderRow(
                    label = "Stereo Balance (PCM Engine)",
                    valueText = balLabel,
                    value = state.stereoBalance,
                    valueRange = -1f..1f,
                    onValueChange = onStereoBalanceChange
                )

                SonoraSliderRow(
                    label = "Playback Speed",
                    valueText = String.format("%.2fx", playbackSpeed),
                    value = playbackSpeed,
                    valueRange = 0.5f..2.0f,
                    onValueChange = onSpeedChange
                )

                SonoraSliderRow(
                    label = "Crossfade",
                    valueText = if (crossfadeSeconds == 0) "Off" else "${crossfadeSeconds}s",
                    value = crossfadeSeconds.toFloat(),
                    valueRange = 0f..12f,
                    steps = 11,
                    onValueChange = { onCrossfadeChange(it.roundToInt()) }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Gapless Playback", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Seamless transitions between continuous album tracks",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = gaplessEnabled, onCheckedChange = onGaplessChange)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Volume Normalization", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            if (state.isLoudnessSupported) "Balances perceived track loudness via LoudnessEnhancer"
                            else "Not exposed by current device audio session",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.volumeNormalizationEnabled,
                        onCheckedChange = onVolumeNormalizationChange,
                        enabled = state.isLoudnessSupported
                    )
                }
            }
        }
    }
}
