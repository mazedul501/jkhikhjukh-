package com.example.feature_visualizer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.design.SonoraSliderRow
import com.example.core.model.TextAlignOption
import com.example.core.model.TextAnimationPreset
import com.example.core.model.TextLayer
import com.example.ui.theme.StudioFont
import kotlin.math.roundToInt

data class TypographyPreset(
    val id: String,
    val label: String,
    val fontKey: String,
    val fontSizeSp: Float,
    val colorArgb: Long,
    val isBold: Boolean,
    val isItalic: Boolean,
    val hasShadow: Boolean,
    val backgroundArgb: Long,
    val alignment: TextAlignOption,
    val letterSpacing: Float,
    val lineSpacingMultiplier: Float,
    val animation: TextAnimationPreset
)

val VisualizerTypographyPresets = listOf(
    TypographyPreset(
        id = "bengali_classic",
        label = "বাংলা Classic",
        fontKey = "hind_siliguri",
        fontSizeSp = 24f,
        colorArgb = 0xFFF5F4FAL,
        isBold = true,
        isItalic = false,
        hasShadow = true,
        backgroundArgb = 0x00000000L,
        alignment = TextAlignOption.CENTER,
        letterSpacing = 0.01f,
        lineSpacingMultiplier = 1.3f,
        animation = TextAnimationPreset.FADE_IN
    ),
    TypographyPreset(
        id = "editorial_sad",
        label = "Editorial",
        fontKey = "playfair",
        fontSizeSp = 24f,
        colorArgb = 0xFFEAE8F8L,
        isBold = false,
        isItalic = true,
        hasShadow = true,
        backgroundArgb = 0x00000000L,
        alignment = TextAlignOption.CENTER,
        letterSpacing = 0.02f,
        lineSpacingMultiplier = 1.32f,
        animation = TextAnimationPreset.SMOOTH_REVEAL
    ),
    TypographyPreset(
        id = "warm_love",
        label = "Soft Rose",
        fontKey = "hind_siliguri",
        fontSizeSp = 24f,
        colorArgb = 0xFFFFB2C8L,
        isBold = true,
        isItalic = false,
        hasShadow = true,
        backgroundArgb = 0x5518121EL,
        alignment = TextAlignOption.CENTER,
        letterSpacing = 0.02f,
        lineSpacingMultiplier = 1.28f,
        animation = TextAnimationPreset.SLIDE_UP
    ),
    TypographyPreset(
        id = "bold_attitude",
        label = "Bold Status",
        fontKey = "outfit",
        fontSizeSp = 25f,
        colorArgb = 0xFFFFFFFFL,
        isBold = true,
        isItalic = false,
        hasShadow = true,
        backgroundArgb = 0x80101116L,
        alignment = TextAlignOption.CENTER,
        letterSpacing = 0.06f,
        lineSpacingMultiplier = 1.2f,
        animation = TextAnimationPreset.POP_UP
    ),
    TypographyPreset(
        id = "minimal_mono",
        label = "Minimal Mono",
        fontKey = "jetbrains_mono",
        fontSizeSp = 20f,
        colorArgb = 0xFFB7A7FFL,
        isBold = false,
        isItalic = false,
        hasShadow = false,
        backgroundArgb = 0x66141620L,
        alignment = TextAlignOption.CENTER,
        letterSpacing = 0.05f,
        lineSpacingMultiplier = 1.3f,
        animation = TextAnimationPreset.TYPEWRITER
    ),
    TypographyPreset(
        id = "bengali_poetry",
        label = "কবিতা Noto",
        fontKey = "noto_bengali",
        fontSizeSp = 23f,
        colorArgb = 0xFFFFE5B4L,
        isBold = true,
        isItalic = false,
        hasShadow = true,
        backgroundArgb = 0x00000000L,
        alignment = TextAlignOption.CENTER,
        letterSpacing = 0.01f,
        lineSpacingMultiplier = 1.35f,
        animation = TextAnimationPreset.WORD_BY_WORD
    )
)

/**
 * Clean, mobile-friendly Text Overlay Editor integrated directly inside the Music Visualizer.
 * Supports English and Bengali (যুক্তাক্ষর, punctuation, line wrapping, mixed-language text).
 */
@Composable
fun TextOverlayEditor(
    layer: TextLayer,
    onLayerChange: (TextLayer) -> Unit,
    onPreviewAnimationTrigger: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = layer.text,
            onValueChange = { onLayerChange(layer.copy(text = it)) },
            placeholder = {
                Text("Write your quote, status or personal message...")
            },
            trailingIcon = {
                if (layer.text.isNotEmpty()) {
                    IconButton(onClick = { onLayerChange(layer.copy(text = "")) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear text")
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            minLines = 2,
            maxLines = 5,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("viz_text_overlay_input")
        )

        // Quick Typography Presets (styles the user's text in one tap)
        Text("Typography Presets", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(VisualizerTypographyPresets, key = { it.id }) { preset ->
                val isSelected = layer.fontKey == preset.fontKey &&
                    layer.colorArgb == preset.colorArgb &&
                    layer.animation == preset.animation
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        onLayerChange(
                            layer.copy(
                                fontKey = preset.fontKey,
                                fontSizeSp = preset.fontSizeSp,
                                colorArgb = preset.colorArgb,
                                isBold = preset.isBold,
                                isItalic = preset.isItalic,
                                hasShadow = preset.hasShadow,
                                backgroundArgb = preset.backgroundArgb,
                                alignment = preset.alignment,
                                letterSpacing = preset.letterSpacing,
                                lineSpacingMultiplier = preset.lineSpacingMultiplier,
                                animation = preset.animation
                            )
                        )
                        onPreviewAnimationTrigger()
                    },
                    label = { Text(preset.label) },
                    modifier = Modifier.testTag("viz_typo_preset_${preset.id}")
                )
            }
        }

        // Font Family
        Text("Font Family (English & বাংলা)", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StudioFont.entries, key = { it.key }) { font ->
                FilterChip(
                    selected = layer.fontKey == font.key,
                    onClick = { onLayerChange(layer.copy(fontKey = font.key)) },
                    label = { Text(font.displayName) },
                    modifier = Modifier.testTag("viz_font_${font.key}")
                )
            }
        }

        // Style toggles (Bold, Italic, Shadow, Background Pill)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = layer.isBold,
                onClick = { onLayerChange(layer.copy(isBold = !layer.isBold)) },
                label = { Text("Bold") }
            )
            FilterChip(
                selected = layer.isItalic,
                onClick = { onLayerChange(layer.copy(isItalic = !layer.isItalic)) },
                label = { Text("Italic") }
            )
            FilterChip(
                selected = layer.hasShadow,
                onClick = { onLayerChange(layer.copy(hasShadow = !layer.hasShadow)) },
                label = { Text("Shadow") }
            )
            FilterChip(
                selected = layer.backgroundArgb != 0x00000000L,
                onClick = {
                    onLayerChange(
                        layer.copy(
                            backgroundArgb = if (layer.backgroundArgb == 0x00000000L) 0x80101116L else 0x00000000L
                        )
                    )
                },
                label = { Text("Backdrop") }
            )
        }

        // Alignment
        Text("Alignment", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextAlignOption.entries.forEach { align ->
                FilterChip(
                    selected = layer.alignment == align,
                    onClick = { onLayerChange(layer.copy(alignment = align)) },
                    label = { Text(align.label) }
                )
            }
        }

        // Text Color
        Text("Font Color", style = MaterialTheme.typography.labelLarge)
        ColorSwatchRow(
            selectedArgb = layer.colorArgb,
            onSelect = { color -> onLayerChange(layer.copy(colorArgb = color)) }
        )

        // Text Animation
        Text("Text Animation", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(TextAnimationPreset.entries, key = { it.key }) { anim ->
                FilterChip(
                    selected = layer.animation == anim,
                    onClick = {
                        onLayerChange(layer.copy(animation = anim))
                        onPreviewAnimationTrigger()
                    },
                    label = { Text(anim.label) },
                    modifier = Modifier.testTag("viz_text_anim_${anim.key}")
                )
            }
        }

        // Fine Sliders
        SonoraSliderRow(
            label = "Font Size",
            valueText = "${layer.fontSizeSp.roundToInt()} sp",
            value = layer.fontSizeSp,
            valueRange = 14f..44f,
            onValueChange = { onLayerChange(layer.copy(fontSizeSp = it)) }
        )
        SonoraSliderRow(
            label = "Text Position X",
            valueText = "${(layer.posXFraction * 100).toInt()}%",
            value = layer.posXFraction,
            valueRange = 0.10f..0.90f,
            onValueChange = { onLayerChange(layer.copy(posXFraction = it)) }
        )
        SonoraSliderRow(
            label = "Text Position Y",
            valueText = "${(layer.posYFraction * 100).toInt()}%",
            value = layer.posYFraction,
            valueRange = 0.10f..0.92f,
            onValueChange = { onLayerChange(layer.copy(posYFraction = it)) }
        )
        SonoraSliderRow(
            label = "Text Opacity",
            valueText = "${(layer.opacity * 100).toInt()}%",
            value = layer.opacity,
            valueRange = 0.15f..1.0f,
            onValueChange = { onLayerChange(layer.copy(opacity = it)) }
        )
        SonoraSliderRow(
            label = "Line Spacing",
            valueText = String.format("%.2fx", layer.lineSpacingMultiplier),
            value = layer.lineSpacingMultiplier,
            valueRange = 0.95f..2.0f,
            onValueChange = { onLayerChange(layer.copy(lineSpacingMultiplier = it)) }
        )
        SonoraSliderRow(
            label = "Letter Spacing",
            valueText = String.format("%.2f", layer.letterSpacing),
            value = layer.letterSpacing,
            valueRange = -0.02f..0.25f,
            onValueChange = { onLayerChange(layer.copy(letterSpacing = it)) }
        )
    }
}
