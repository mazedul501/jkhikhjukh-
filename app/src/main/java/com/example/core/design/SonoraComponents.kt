package com.example.core.design

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.LocalSonoraIsDark
import com.example.ui.theme.SonoraDarkGlassBorderEnd
import com.example.ui.theme.SonoraDarkGlassBorderStart
import com.example.ui.theme.SonoraLightGlassBorderEnd
import com.example.ui.theme.SonoraLightGlassBorderStart

/**
 * Ambient Obsidian Black & Crimson Glow canvas backdrop that gives frosted glassmorphism
 * panels genuine depth and luminous red light refraction behind every screen.
 */
@Composable
fun SonoraGlassBackdrop(
    modifier: Modifier = Modifier,
    accentGlowColor: Color = MaterialTheme.colorScheme.primary,
    secondaryGlowColor: Color = MaterialTheme.colorScheme.secondary,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalSonoraIsDark.current
    val baseBg = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
            .drawBehind {
                val w = size.width
                val h = size.height
                if (isDark) {
                    // Deep obsidian vertical vignette
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0A0507),
                                Color(0xFF050507),
                                Color(0xFF0B0407)
                            )
                        )
                    )
                    // Top-left luminous crimson orb (controlled so foreground crimson accents stay sharp)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentGlowColor.copy(alpha = 0.20f),
                                accentGlowColor.copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.14f, h * 0.08f),
                            radius = w * 0.80f
                        ),
                        radius = w * 0.80f,
                        center = Offset(w * 0.14f, h * 0.08f)
                    )
                    // Mid-right deep ember crimson aura
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentGlowColor.copy(alpha = 0.13f),
                                secondaryGlowColor.copy(alpha = 0.04f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.92f, h * 0.44f),
                            radius = w * 0.72f
                        ),
                        radius = w * 0.72f,
                        center = Offset(w * 0.92f, h * 0.44f)
                    )
                    // Bottom-center subtle crimson floor reflection behind mini player & nav dock
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentGlowColor.copy(alpha = 0.15f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.50f, h * 0.96f),
                            radius = w * 0.70f
                        ),
                        radius = w * 0.70f,
                        center = Offset(w * 0.50f, h * 0.96f)
                    )
                } else {
                    // Soft frosted rose-pearl gradient in Light Mode
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFFFF7F8),
                                Color(0xFFF6EDF0),
                                Color(0xFFFAF3F5)
                            )
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentGlowColor.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.15f, h * 0.08f),
                            radius = w * 0.82f
                        ),
                        radius = w * 0.82f,
                        center = Offset(w * 0.15f, h * 0.08f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                secondaryGlowColor.copy(alpha = 0.12f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.90f, h * 0.65f),
                            radius = w * 0.72f
                        ),
                        radius = w * 0.72f,
                        center = Offset(w * 0.90f, h * 0.65f)
                    )
                }
            },
        content = content
    )
}

/**
 * Reusable frosted glass surface modifier with translucent fill, subtle crimson tint option,
 * and specular top-left-to-bottom-right glass rim highlight.
 */
@Composable
fun Modifier.sonoraGlass(
    shape: Shape = RoundedCornerShape(20.dp),
    accentTint: Boolean = false,
    elevated: Boolean = false
): Modifier {
    val isDark = LocalSonoraIsDark.current
    val primary = MaterialTheme.colorScheme.primary

    val fillBrush = if (isDark) {
        val topAlpha = if (elevated) 0.18f else 0.13f
        val baseTop = if (accentTint) primary.copy(alpha = 0.22f) else Color.White.copy(alpha = topAlpha)
        val baseMid = Color(0xFF150D11).copy(alpha = if (elevated) 0.86f else 0.76f)
        val baseBot = Color(0xFF0A0608).copy(alpha = if (elevated) 0.92f else 0.84f)
        Brush.linearGradient(
            colors = listOf(baseTop, baseMid, baseBot)
        )
    } else {
        val top = if (accentTint) primary.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.92f)
        val bot = Color.White.copy(alpha = if (elevated) 0.86f else 0.78f)
        Brush.linearGradient(colors = listOf(top, bot))
    }

    val borderBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                if (accentTint) primary.copy(alpha = 0.65f) else SonoraDarkGlassBorderStart,
                primary.copy(alpha = 0.28f),
                SonoraDarkGlassBorderEnd
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                SonoraLightGlassBorderStart,
                if (accentTint) primary.copy(alpha = 0.42f) else SonoraLightGlassBorderEnd
            )
        )
    }

    return this
        .clip(shape)
        .background(fillBrush)
        .border(width = 1.dp, brush = borderBrush, shape = shape)
}

/**
 * Frosted glass card container with optional click interaction and crimson highlight tint.
 */
@Composable
fun SonoraGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    accentTint: Boolean = false,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseMod = modifier.sonoraGlass(shape = shape, accentTint = accentTint, elevated = elevated)
    val finalMod = if (onClick != null) baseMod.clickable(onClick = onClick) else baseMod

    Column(
        modifier = finalMod,
        content = content
    )
}

@Composable
fun SonoraAlbumArt(
    artworkUri: Uri?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    placeholderIcon: ImageVector = Icons.Rounded.MusicNote
) {
    val isDark = LocalSonoraIsDark.current
    val shape = RoundedCornerShape(cornerRadius)
    val bgBrush = Brush.linearGradient(
        listOf(
            if (isDark) Color(0xFF1F1116) else MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.32f else 0.18f),
            if (isDark) Color(0xFF0D080A) else MaterialTheme.colorScheme.surface
        )
    )
    val rimColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.7f)

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(0.75.dp, rimColor, shape),
        contentAlignment = Alignment.Center
    ) {
        if (artworkUri != null) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(artworkUri)
                    .crossfade(200)
                    .size(512)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = placeholderIcon,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFFFFD8DF) else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            )
        } else {
            Icon(
                imageVector = placeholderIcon,
                contentDescription = contentDescription,
                tint = if (isDark) Color(0xFFFFD8DF) else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun SonoraSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun SonoraEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val isDark = LocalSonoraIsDark.current
        Box(
            modifier = Modifier
                .size(76.dp)
                .sonoraGlass(shape = RoundedCornerShape(24.dp), accentTint = true, elevated = true),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isDark) Color.White else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (primaryActionLabel != null && onPrimaryAction != null) {
            Spacer(Modifier.height(20.dp))
            Button(onClick = onPrimaryAction) {
                Text(primaryActionLabel)
            }
        }
        if (secondaryActionLabel != null && onSecondaryAction != null) {
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onSecondaryAction) {
                Text(secondaryActionLabel)
            }
        }
    }
}

@Composable
fun SonoraSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    steps: Int = 0
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                color = if (LocalSonoraIsDark.current) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
        )
    }
}

fun Color.luminanceSafeTextColor(): Color {
    val luma = 0.299f * red + 0.587f * green + 0.114f * blue
    return if (luma > 0.58f) Color(0xFF0A0709) else Color(0xFFFAF6F7)
}
