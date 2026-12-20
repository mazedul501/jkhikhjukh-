package com.example.feature_visualizer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.design.sonoraGlass
import com.example.core.model.VisualizerStyle
import com.example.ui.theme.LocalSonoraIsDark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

data class SpectrumPalettePreset(
    val key: String,
    val label: String,
    val primaryArgb: Long,
    val secondaryArgb: Long
)

val SpectrumDualPalettes = listOf(
    SpectrumPalettePreset("crimson_fire", "Crimson Fire", 0xFFFF2442L, 0xFFFF8A65L),
    SpectrumPalettePreset("ruby_gold", "Ruby Gold", 0xFFFF2442L, 0xFFFFD166L),
    SpectrumPalettePreset("cyber_violet", "Cyber Violet", 0xFFFF3B6BL, 0xFF8B75FFL),
    SpectrumPalettePreset("neon_cyan", "Neon Cyan", 0xFF38D4F5L, 0xFF8B75FFL),
    SpectrumPalettePreset("emerald_pulse", "Emerald", 0xFF2ED997L, 0xFF38D4F5L),
    SpectrumPalettePreset("sunset_rose", "Sunset Rose", 0xFFE879F9L, 0xFFFF6E82L),
    SpectrumPalettePreset("pure_ice", "Pure Ice", 0xFFFAF6F7L, 0xFF8EC5FCL)
)

private val SpectrumCategories = listOf(
    "All",
    "Radial",
    "Wave",
    "Bars",
    "Scenic",
    "Particles",
    "Minimal"
)

@Composable
fun SpectrumStylePicker(
    selectedStyle: VisualizerStyle,
    primaryColorArgb: Long,
    secondaryColorArgb: Long,
    onSelectStyle: (VisualizerStyle) -> Unit,
    onSelectDualPalette: (Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf("All") }
    val filteredStyles = remember(selectedCategory) {
        if (selectedCategory == "All") {
            VisualizerStyle.entries
        } else {
            VisualizerStyle.entries.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        }
    }
    val primaryColor = Color(primaryColorArgb)
    val secondaryColor = Color(secondaryColorArgb)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Spectrum Styles (${VisualizerStyle.entries.size})",
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                text = "${selectedStyle.label} • ${selectedStyle.category}",
                style = MaterialTheme.typography.labelMedium,
                color = if (LocalSonoraIsDark.current) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            )
        }

        // Category Filter Row
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SpectrumCategories) { category ->
                val count = if (category == "All") {
                    VisualizerStyle.entries.size
                } else {
                    VisualizerStyle.entries.count { it.category.equals(category, ignoreCase = true) }
                }
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    label = { Text("$category ($count)") },
                    modifier = Modifier.testTag("viz_cat_${category.lowercase()}")
                )
            }
        }

        // 15 Aesthetic Frosted-Glass Style Cards with Live Miniature Silhouette Previews
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filteredStyles, key = { it.key }) { style ->
                val isSelected = style == selectedStyle
                SpectrumStyleCard(
                    style = style,
                    selected = isSelected,
                    primaryColor = primaryColor,
                    secondaryColor = secondaryColor,
                    onClick = { onSelectStyle(style) }
                )
            }
        }

        // Curated Dual-Tone Neon & Glass Palettes
        Text(
            text = "Dual-Tone Glow Themes",
            style = MaterialTheme.typography.labelLarge
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SpectrumDualPalettes, key = { it.key }) { palette ->
                val isSelected = palette.primaryArgb == primaryColorArgb &&
                    palette.secondaryArgb == secondaryColorArgb
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .sonoraGlass(
                            shape = RoundedCornerShape(14.dp),
                            accentTint = isSelected,
                            elevated = isSelected
                        )
                        .clickable { onSelectDualPalette(palette.primaryArgb, palette.secondaryArgb) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("viz_palette_${palette.key}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(palette.primaryArgb), Color(palette.secondaryArgb))
                                )
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = Color.White.copy(alpha = if (isSelected) 0.9f else 0.3f),
                                shape = CircleShape
                            )
                    )
                    Text(
                        text = palette.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SpectrumStyleCard(
    style: VisualizerStyle,
    selected: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(106.dp)
            .heightIn(min = 104.dp)
            .sonoraGlass(
                shape = RoundedCornerShape(16.dp),
                accentTint = selected,
                elevated = selected
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .testTag("viz_style_${style.key}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0A0608).copy(alpha = 0.72f)),
            contentAlignment = Alignment.Center
        ) {
            SpectrumMiniGlyph(
                style = style,
                primary = primaryColor,
                secondary = secondaryColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .padding(4.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = style.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = style.category,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) {
                if (LocalSonoraIsDark.current) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1
        )
    }
}

/**
 * Distinct miniature Canvas silhouette for each of the 15 spectrum styles so users can
 * recognize every visual effect at a glance before tapping.
 */
@Composable
private fun SpectrumMiniGlyph(
    style: VisualizerStyle,
    primary: Color,
    secondary: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val rBase = min(w, h) * 0.27f
        val grad = Brush.linearGradient(listOf(primary, secondary))

        when (style) {
            VisualizerStyle.CIRCULAR_SPECTRUM -> {
                drawCircle(primary.copy(alpha = 0.35f), radius = rBase, center = Offset(cx, cy), style = Stroke(1.5f))
                val count = 18
                for (i in 0 until count) {
                    val a = (i.toFloat() / count) * 2.0 * PI
                    val len = rBase * (0.35f + 0.55f * ((sin(i * 1.3) + 1.0) / 2.0).toFloat())
                    drawLine(
                        brush = grad,
                        start = Offset(cx + cos(a).toFloat() * rBase, cy + sin(a).toFloat() * rBase),
                        end = Offset(cx + cos(a).toFloat() * (rBase + len), cy + sin(a).toFloat() * (rBase + len)),
                        strokeWidth = 2.2f,
                        cap = StrokeCap.Round
                    )
                }
            }
            VisualizerStyle.LOTUS_PETALS -> {
                val petals = 8
                for (i in 0 until petals) {
                    val deg = i * (360f / petals)
                    rotate(deg, pivot = Offset(cx, cy)) {
                        val p = Path().apply {
                            moveTo(cx, cy - rBase * 0.55f)
                            quadraticTo(cx + rBase * 0.55f, cy - rBase * 1.15f, cx, cy - rBase * 1.75f)
                            quadraticTo(cx - rBase * 0.55f, cy - rBase * 1.15f, cx, cy - rBase * 0.55f)
                            close()
                        }
                        drawPath(p, color = (if (i % 2 == 0) primary else secondary).copy(alpha = 0.35f))
                        drawPath(p, brush = grad, style = Stroke(1.5f))
                    }
                }
            }
            VisualizerStyle.ORBITAL_GALAXY -> {
                listOf(-25f, 25f, 75f).forEachIndexed { idx, deg ->
                    rotate(deg, pivot = Offset(cx, cy)) {
                        drawOval(
                            color = (if (idx % 2 == 0) primary else secondary).copy(alpha = 0.7f),
                            topLeft = Offset(cx - rBase * 1.65f, cy - rBase * 0.62f),
                            size = Size(rBase * 3.3f, rBase * 1.24f),
                            style = Stroke(1.6f)
                        )
                        drawCircle(Color.White, radius = 2.5f, center = Offset(cx + rBase * 1.55f, cy))
                    }
                }
                drawCircle(primary, radius = 3.2f, center = Offset(cx, cy))
            }
            VisualizerStyle.WAVE_RING -> {
                val p = Path()
                val steps = 32
                for (i in 0..steps) {
                    val a = (i.toFloat() / steps) * 2.0 * PI
                    val wave = rBase * 1.22f + sin(a * 5.0).toFloat() * rBase * 0.32f
                    val px = cx + cos(a).toFloat() * wave
                    val py = cy + sin(a).toFloat() * wave
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                p.close()
                drawPath(p, color = primary.copy(alpha = 0.25f), style = Stroke(5.5f))
                drawPath(p, brush = grad, style = Stroke(2.2f))
            }
            VisualizerStyle.BASS_PULSE -> {
                listOf(0.8f, 1.25f, 1.7f).forEachIndexed { idx, mult ->
                    drawCircle(
                        color = (if (idx % 2 == 0) primary else secondary).copy(alpha = 0.85f - idx * 0.22f),
                        radius = rBase * mult,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.6f - idx * 0.5f)
                    )
                }
                drawArc(
                    color = Color.White.copy(alpha = 0.85f),
                    startAngle = -55f,
                    sweepAngle = 75f,
                    useCenter = false,
                    topLeft = Offset(cx - rBase * 1.45f, cy - rBase * 1.45f),
                    size = Size(rBase * 2.9f, rBase * 2.9f),
                    style = Stroke(2.4f, cap = StrokeCap.Round)
                )
            }
            VisualizerStyle.PRISM_POLYGON -> {
                listOf(1.55f to 0.0, 1.05f to 0.52).forEachIndexed { layer, (mult, phase) ->
                    val sides = 6
                    val p = Path()
                    for (i in 0..sides) {
                        val a = (i.toFloat() / sides) * 2.0 * PI + phase
                        val rad = rBase * mult
                        val px = cx + cos(a).toFloat() * rad
                        val py = cy + sin(a).toFloat() * rad
                        if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                    }
                    p.close()
                    drawPath(p, color = (if (layer == 0) primary else secondary).copy(alpha = 0.22f))
                    drawPath(p, color = if (layer == 0) primary else secondary, style = Stroke(2f))
                }
            }
            VisualizerStyle.VINYL_ARCS -> {
                listOf(
                    Triple(0.85f, -40f, 120f),
                    Triple(1.22f, 60f, 150f),
                    Triple(1.60f, 200f, 110f)
                ).forEachIndexed { idx, (mult, start, sweep) ->
                    val r = rBase * mult
                    drawArc(
                        color = if (idx % 2 == 0) primary else secondary,
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(cx - r, cy - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = 3f, cap = StrokeCap.Round)
                    )
                }
            }
            VisualizerStyle.WAVEFORM -> {
                listOf(0.0 to primary, 1.2 to secondary).forEach { (phase, col) ->
                    val p = Path()
                    for (xInt in 0..24) {
                        val frac = xInt / 24f
                        val x = w * 0.06f + frac * w * 0.88f
                        val env = sin(frac * PI).toFloat()
                        val y = cy + sin(frac * 3.0 * PI + phase).toFloat() * h * 0.34f * env
                        if (xInt == 0) p.moveTo(x, y) else p.lineTo(x, y)
                    }
                    drawPath(p, color = col.copy(alpha = 0.35f), style = Stroke(6f, cap = StrokeCap.Round))
                    drawPath(p, color = col, style = Stroke(2.2f, cap = StrokeCap.Round))
                }
            }
            VisualizerStyle.LINEAR_SPECTRUM -> {
                val heights = floatArrayOf(0.35f, 0.72f, 0.95f, 0.6f, 0.85f, 0.45f, 0.75f, 0.38f)
                val base = h * 0.78f
                val step = (w * 0.84f) / heights.size
                heights.forEachIndexed { i, v ->
                    val x = w * 0.08f + i * step + step * 0.16f
                    val bw = step * 0.68f
                    val bh = h * 0.58f * v
                    drawRoundRect(
                        brush = grad,
                        topLeft = Offset(x, base - bh),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRoundRect(
                        color = primary.copy(alpha = 0.28f),
                        topLeft = Offset(x, base + 2f),
                        size = Size(bw, bh * 0.25f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }
            }
            VisualizerStyle.MIRROR_SPECTRUM -> {
                val heights = floatArrayOf(0.25f, 0.55f, 0.88f, 1f, 0.88f, 0.55f, 0.25f)
                val step = (w * 0.84f) / heights.size
                drawLine(Color.White.copy(alpha = 0.35f), Offset(w * 0.06f, cy), Offset(w * 0.94f, cy), 1.4f)
                heights.forEachIndexed { i, v ->
                    val x = w * 0.08f + i * step + step * 0.5f
                    val half = h * 0.38f * v
                    drawLine(grad, Offset(x, cy - half), Offset(x, cy + half), strokeWidth = 4.2f, cap = StrokeCap.Round)
                }
            }
            VisualizerStyle.LED_MATRIX -> {
                val cols = 7
                val levels = intArrayOf(2, 4, 5, 3, 5, 4, 2)
                val cellW = (w * 0.84f) / cols
                val cellH = (h * 0.78f) / 5
                for (c in 0 until cols) {
                    for (r in 0 until 5) {
                        val lit = r < levels[c]
                        val x = w * 0.08f + c * cellW + 1.5f
                        val y = h * 0.88f - (r + 1) * cellH + 1.5f
                        drawRoundRect(
                            color = when {
                                !lit -> Color.White.copy(alpha = 0.1f)
                                r >= 4 -> Color.White
                                r >= 2 -> secondary
                                else -> primary
                            },
                            topLeft = Offset(x, y),
                            size = Size(cellW - 3f, cellH - 3f),
                            cornerRadius = CornerRadius(2f, 2f)
                        )
                    }
                }
            }
            VisualizerStyle.DNA_HELIX -> {
                val p1 = Path()
                val p2 = Path()
                for (i in 0..20) {
                    val f = i / 20f
                    val x = w * 0.08f + f * w * 0.84f
                    val dy = sin(f * 2.5 * PI).toFloat() * h * 0.30f
                    val y1 = cy + dy
                    val y2 = cy - dy
                    if (i == 0) {
                        p1.moveTo(x, y1)
                        p2.moveTo(x, y2)
                    } else {
                        p1.lineTo(x, y1)
                        p2.lineTo(x, y2)
                    }
                    if (i % 3 == 0) {
                        drawLine(Color.White.copy(alpha = 0.35f), Offset(x, y1), Offset(x, y2), 1.4f)
                        drawCircle(primary, 2.6f, Offset(x, y1))
                        drawCircle(secondary, 2.6f, Offset(x, y2))
                    }
                }
                drawPath(p1, primary, style = Stroke(2f))
                drawPath(p2, secondary, style = Stroke(2f))
            }
            VisualizerStyle.NEON_SPECTRUM -> {
                val base = h * 0.84f
                val back = Path().apply {
                    moveTo(w * 0.06f, base)
                    lineTo(w * 0.28f, h * 0.34f)
                    lineTo(w * 0.48f, h * 0.56f)
                    lineTo(w * 0.68f, h * 0.22f)
                    lineTo(w * 0.94f, base)
                    close()
                }
                drawPath(back, secondary.copy(alpha = 0.32f))
                drawPath(back, secondary, style = Stroke(1.8f))
                val front = Path().apply {
                    moveTo(w * 0.06f, base)
                    lineTo(w * 0.22f, h * 0.52f)
                    lineTo(w * 0.44f, h * 0.30f)
                    lineTo(w * 0.66f, h * 0.54f)
                    lineTo(w * 0.82f, h * 0.42f)
                    lineTo(w * 0.94f, base)
                    close()
                }
                drawPath(front, primary.copy(alpha = 0.42f))
                drawPath(front, primary, style = Stroke(2f))
            }
            VisualizerStyle.STARDUST_WAVE -> {
                val p = Path()
                for (i in 0..20) {
                    val f = i / 20f
                    val x = w * 0.06f + f * w * 0.88f
                    val y = h * 0.64f + sin(f * 2.5 * PI).toFloat() * h * 0.16f
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                drawPath(p, brush = grad, style = Stroke(2.2f, cap = StrokeCap.Round))
                val stars = listOf(
                    Triple(0.18f, 0.32f, 2.8f),
                    Triple(0.36f, 0.22f, 3.4f),
                    Triple(0.54f, 0.36f, 2.4f),
                    Triple(0.72f, 0.20f, 3.2f),
                    Triple(0.84f, 0.38f, 2.5f)
                )
                stars.forEachIndexed { idx, (fx, fy, rad) ->
                    val col = if (idx % 2 == 0) primary else secondary
                    drawCircle(col.copy(alpha = 0.38f), rad * 2f, Offset(w * fx, h * fy))
                    drawCircle(Color.White, rad * 0.7f, Offset(w * fx, h * fy))
                }
            }
            VisualizerStyle.MINIMAL_SPECTRUM -> {
                val heights = floatArrayOf(0.28f, 0.58f, 0.82f, 0.50f, 0.90f, 0.62f, 0.36f, 0.65f, 0.30f)
                val step = (w * 0.84f) / heights.size
                heights.forEachIndexed { i, v ->
                    val x = w * 0.08f + i * step + step * 0.5f
                    val half = h * 0.32f * v
                    drawLine(grad, Offset(x, cy - half), Offset(x, cy + half), strokeWidth = 1.6f)
                    drawCircle(Color.White, radius = 2.2f, center = Offset(x, cy - half))
                    drawCircle(secondary, radius = 1.8f, center = Offset(x, cy + half))
                }
            }
        }
    }
}
