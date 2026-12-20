package com.example.feature_visualizer

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.core.model.StudioProjectConfig
import com.example.core.model.VisualizerStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * High-craft native Canvas renderer for all 15 SONORA Audio Spectrum styles.
 * Shared identically between real-time Compose preview and MediaCodec MP4 export.
 */
class SpectrumStyleRenderer {

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        style = Paint.Style.STROKE
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        style = Paint.Style.STROKE
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val pathA = Path()
    private val pathB = Path()
    private val arcRect = RectF()
    private val barRect = RectF()

    fun draw(
        canvas: Canvas,
        w: Float,
        h: Float,
        cx: Float,
        cy: Float,
        photoRadius: Float,
        config: StudioProjectConfig,
        spectrum: AudioSpectrumFrame,
        timeMs: Long
    ) {
        val primary = config.spectrumColorArgb.toInt()
        val secondary = config.spectrumSecondaryColorArgb.toInt()
        val minDim = min(w, h)
        val heightFactor = config.spectrumHeight.coerceIn(0.25f, 1.5f)
        val thickScale = (0.45f + config.spectrumThickness).coerceIn(0.45f, 1.85f)
        val baseStroke = (minDim * 0.0075f * thickScale).coerceAtLeast(2f)
        val tSec = (timeMs / 1000f) * config.animationSpeed

        when (config.visualizerStyle) {
            VisualizerStyle.CIRCULAR_SPECTRUM -> drawSolarCrown(
                canvas, cx, cy, photoRadius, minDim, heightFactor, baseStroke, primary, secondary, spectrum, tSec
            )
            VisualizerStyle.LOTUS_PETALS -> drawLotusBloom(
                canvas, cx, cy, photoRadius, minDim, heightFactor, baseStroke, primary, secondary, spectrum, tSec
            )
            VisualizerStyle.ORBITAL_GALAXY -> drawStarlightOrbit(
                canvas, cx, cy, photoRadius, minDim, heightFactor, baseStroke, primary, secondary, spectrum, tSec
            )
            VisualizerStyle.WAVE_RING -> drawCyberHalo(
                canvas, cx, cy, photoRadius, minDim, heightFactor, baseStroke, primary, secondary, spectrum, tSec
            )
            VisualizerStyle.BASS_PULSE -> drawShockwave(
                canvas, cx, cy, photoRadius, minDim, heightFactor, baseStroke, primary, secondary, spectrum, config.bassSensitivity, tSec
            )
            VisualizerStyle.PRISM_POLYGON -> drawCrystalPrism(
                canvas, cx, cy, photoRadius, minDim, heightFactor, baseStroke, primary, secondary, spectrum, tSec
            )
            VisualizerStyle.VINYL_ARCS -> drawArcReactor(
                canvas, cx, cy, photoRadius, minDim, heightFactor, baseStroke, primary, secondary, spectrum, tSec
            )
            VisualizerStyle.WAVEFORM -> drawAuroraSilk(
                canvas, w, h, config.spectrumPosY, minDim, heightFactor, baseStroke, primary, secondary, spectrum, tSec
            )
            VisualizerStyle.LINEAR_SPECTRUM -> drawGlassBars(
                canvas, w, h, config.spectrumPosY, minDim, heightFactor, thickScale, primary, secondary, spectrum
            )
            VisualizerStyle.MIRROR_SPECTRUM -> drawSymmetry(
                canvas, w, h, config.spectrumPosY, minDim, heightFactor, thickScale, primary, secondary, spectrum
            )
            VisualizerStyle.LED_MATRIX -> drawLedBlocks(
                canvas, w, h, config.spectrumPosY, minDim, heightFactor, primary, secondary, spectrum
            )
            VisualizerStyle.DNA_HELIX -> drawSonicHelix(
                canvas, w, h, config.spectrumPosY, minDim, heightFactor, baseStroke, primary, secondary, spectrum, tSec
            )
            VisualizerStyle.NEON_SPECTRUM -> drawNeonPeaks(
                canvas, w, h, config.spectrumPosY, minDim, heightFactor, baseStroke, primary, secondary, spectrum, tSec
            )
            VisualizerStyle.STARDUST_WAVE -> drawStardust(
                canvas, w, h, config.spectrumPosY, minDim, heightFactor, baseStroke, primary, secondary, spectrum, tSec
            )
            VisualizerStyle.MINIMAL_SPECTRUM -> drawSilkDots(
                canvas, w, h, config.spectrumPosY, minDim, heightFactor, baseStroke, primary, secondary, spectrum, tSec
            )
        }
        strokePaint.shader = null
        fillPaint.shader = null
        glowPaint.shader = null
        dotPaint.shader = null
    }

    // 1. SOLAR CROWN: Mirrored tapered rays + luminous halo + floating orbiting peak sparks
    private fun drawSolarCrown(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        photoRadius: Float,
        minDim: Float,
        heightFactor: Float,
        baseStroke: Float,
        primary: Int,
        secondary: Int,
        spectrum: AudioSpectrumFrame,
        tSec: Float
    ) {
        val bars = spectrum.bars
        val count = 64
        val baseR = photoRadius * 1.10f
        val maxOuter = minDim * 0.17f * heightFactor
        val maxInner = minDim * 0.032f * heightFactor

        // Soft glowing corona ring behind rays
        glowPaint.shader = null
        glowPaint.color = withAlpha(primary, (70 + spectrum.bass * 110).toInt())
        glowPaint.strokeWidth = baseStroke * 2.4f
        canvas.drawCircle(cx, cy, baseR, glowPaint)

        // Crisp inner hairline ring
        strokePaint.shader = null
        strokePaint.color = withAlpha(Color.WHITE, 160)
        strokePaint.strokeWidth = (baseStroke * 0.45f).coerceAtLeast(1.5f)
        canvas.drawCircle(cx, cy, baseR, strokePaint)

        val rotOffset = tSec * 0.14f
        for (i in 0 until count) {
            // Symmetrical mirror mapping around circle
            val half = count / 2
            val mirrorIdx = if (i < half) i else (count - 1 - i)
            val srcIdx = ((mirrorIdx.toFloat() / half) * (bars.size - 1)).toInt().coerceIn(0, bars.lastIndex)
            val amp = bars[srcIdx].coerceIn(0.04f, 1f)
            val angle = (i.toFloat() / count) * 2.0 * PI - PI / 2.0 + rotOffset
            val ca = cos(angle).toFloat()
            val sa = sin(angle).toFloat()

            val outerLen = maxOuter * amp
            val innerLen = maxInner * amp
            val color = lerpColor(primary, secondary, (mirrorIdx.toFloat() / half))

            // Outer soft glow pass
            glowPaint.color = withAlpha(color, 72)
            glowPaint.strokeWidth = baseStroke * 1.9f
            canvas.drawLine(
                cx + ca * baseR, cy + sa * baseR,
                cx + ca * (baseR + outerLen), cy + sa * (baseR + outerLen),
                glowPaint
            )

            // Crisp tapered ray
            strokePaint.color = color
            strokePaint.strokeWidth = baseStroke * 0.85f
            canvas.drawLine(
                cx + ca * (baseR - innerLen), cy + sa * (baseR - innerLen),
                cx + ca * (baseR + outerLen), cy + sa * (baseR + outerLen),
                strokePaint
            )

            // Floating spark tip on energetic bands
            if (amp > 0.24f) {
                val sparkR = baseR + outerLen + minDim * 0.016f
                dotPaint.color = withAlpha(Color.WHITE, (130 + amp * 125).toInt())
                canvas.drawCircle(
                    cx + ca * sparkR,
                    cy + sa * sparkR,
                    (baseStroke * 0.55f).coerceAtLeast(2f),
                    dotPaint
                )
            }
        }
    }

    // 2. LOTUS BLOOM: Layered translucent Bézier floral mandala petals expanding with bass & mids
    private fun drawLotusBloom(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        photoRadius: Float,
        minDim: Float,
        heightFactor: Float,
        baseStroke: Float,
        primary: Int,
        secondary: Int,
        spectrum: AudioSpectrumFrame,
        tSec: Float
    ) {
        val baseR = photoRadius * 0.98f
        val maxBloom = minDim * 0.21f * heightFactor
        val bars = spectrum.bars

        // Two counter-rotating translucent petal rings
        for (layer in 0..1) {
            val petalCount = if (layer == 0) 12 else 16
            val rot = if (layer == 0) tSec * 0.22f else -tSec * 0.16f + (PI / petalCount).toFloat()
            val layerScale = if (layer == 0) 1.0f else 0.78f
            val baseColor = if (layer == 0) primary else secondary

            for (p in 0 until petalCount) {
                val bandIdx = ((p.toFloat() / petalCount) * (bars.size * 0.7f)).toInt().coerceIn(0, bars.lastIndex)
                val amp = (bars[bandIdx] * 0.75f + spectrum.bass * 0.45f).coerceIn(0.12f, 1.15f)
                val centerAngle = (p.toFloat() / petalCount) * 2.0 * PI + rot
                val spread = (PI / petalCount) * (if (layer == 0) 1.18 else 0.95)
                val tipR = baseR + maxBloom * amp * layerScale
                val ctrlR = baseR + (tipR - baseR) * 0.58f

                val leftA = centerAngle - spread
                val rightA = centerAngle + spread

                val xStart = cx + cos(leftA).toFloat() * baseR
                val yStart = cy + sin(leftA).toFloat() * baseR
                val xCtrl1 = cx + cos(centerAngle - spread * 0.55).toFloat() * ctrlR
                val yCtrl1 = cy + sin(centerAngle - spread * 0.55).toFloat() * ctrlR
                val xTip = cx + cos(centerAngle).toFloat() * tipR
                val yTip = cy + sin(centerAngle).toFloat() * tipR
                val xCtrl2 = cx + cos(centerAngle + spread * 0.55).toFloat() * ctrlR
                val yCtrl2 = cy + sin(centerAngle + spread * 0.55).toFloat() * ctrlR
                val xEnd = cx + cos(rightA).toFloat() * baseR
                val yEnd = cy + sin(rightA).toFloat() * baseR

                pathA.reset()
                pathA.moveTo(xStart, yStart)
                pathA.quadTo(xCtrl1, yCtrl1, xTip, yTip)
                pathA.quadTo(xCtrl2, yCtrl2, xEnd, yEnd)
                pathA.close()

                fillPaint.shader = RadialGradient(
                    cx, cy, tipR.coerceAtLeast(8f),
                    intArrayOf(
                        withAlpha(baseColor, if (layer == 0) 40 else 55),
                        withAlpha(lerpColor(baseColor, Color.WHITE, 0.25f), if (layer == 0) 115 else 90)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawPath(pathA, fillPaint)

                strokePaint.shader = null
                strokePaint.color = withAlpha(lerpColor(baseColor, Color.WHITE, 0.45f), if (layer == 0) 200 else 155)
                strokePaint.strokeWidth = (baseStroke * 0.55f).coerceAtLeast(1.5f)
                canvas.drawPath(pathA, strokePaint)
            }
        }
    }

    // 3. STARLIGHT ORBIT: 3 tilted 3D elliptical orbital rings with glowing audio-reactive star nodes
    private fun drawStarlightOrbit(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        photoRadius: Float,
        minDim: Float,
        heightFactor: Float,
        baseStroke: Float,
        primary: Int,
        secondary: Int,
        spectrum: AudioSpectrumFrame,
        tSec: Float
    ) {
        val orbitTilts = floatArrayOf(-26f, 34f, 88f)
        val orbitSpeeds = floatArrayOf(0.55f, -0.42f, 0.30f)
        val orbitRatios = floatArrayOf(0.46f, 0.58f, 0.38f)
        val energyBoost = 1f + spectrum.bass * 0.22f * heightFactor

        for (o in 0..2) {
            val rx = photoRadius * (1.34f + o * 0.14f) * energyBoost
            val ry = rx * orbitRatios[o]
            val tilt = orbitTilts[o] + sin((tSec * 0.4f + o).toDouble()).toFloat() * 8f
            val ringColor = if (o == 1) secondary else primary

            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(tilt)

            arcRect.set(-rx, -ry, rx, ry)
            // Soft luminous orbital glow
            glowPaint.shader = null
            glowPaint.color = withAlpha(ringColor, 68)
            glowPaint.strokeWidth = baseStroke * 2.6f
            canvas.drawOval(arcRect, glowPaint)

            // Crisp orbital path
            strokePaint.shader = LinearGradient(-rx, 0f, rx, 0f, primary, secondary, Shader.TileMode.CLAMP)
            strokePaint.strokeWidth = (baseStroke * 0.65f).coerceAtLeast(1.8f)
            canvas.drawOval(arcRect, strokePaint)

            // Orbiting star nodes along the ellipse
            val nodeCount = 6
            for (n in 0 until nodeCount) {
                val bandIdx = ((o * nodeCount + n) * 2).coerceIn(0, spectrum.bars.lastIndex)
                val amp = spectrum.bars[bandIdx]
                val theta = (n.toFloat() / nodeCount) * 2.0 * PI + tSec * orbitSpeeds[o]
                val nx = cos(theta).toFloat() * rx
                val ny = sin(theta).toFloat() * ry
                val starR = (minDim * (0.008f + amp * 0.016f * heightFactor)).coerceAtLeast(3f)

                // Star halo
                dotPaint.shader = RadialGradient(
                    nx, ny, (starR * 3.0f).coerceAtLeast(4f),
                    intArrayOf(withAlpha(ringColor, 185), Color.TRANSPARENT),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(nx, ny, starR * 3.0f, dotPaint)

                // Bright white star core
                dotPaint.shader = null
                dotPaint.color = Color.WHITE
                canvas.drawCircle(nx, ny, starR * 0.72f, dotPaint)
            }
            canvas.restore()
        }
    }

    // 4. CYBER HALO: Dual counter-rotating smooth harmonic spline ribbons with glowing translucent band
    private fun drawCyberHalo(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        photoRadius: Float,
        minDim: Float,
        heightFactor: Float,
        baseStroke: Float,
        primary: Int,
        secondary: Int,
        spectrum: AudioSpectrumFrame,
        tSec: Float
    ) {
        val baseR = photoRadius * 1.15f
        val maxAmp = minDim * 0.13f * heightFactor
        val bars = spectrum.bars
        val pts = 48

        buildSmoothPolarPath(pathA, cx, cy, baseR, maxAmp, pts, tSec * 0.45f) { i ->
            val idx = ((i % (pts / 2)).toFloat() / (pts / 2) * (bars.size - 1)).toInt().coerceIn(0, bars.lastIndex)
            bars[idx] * 0.95f + sin(i * 0.5 + tSec * 2.2).toFloat() * 0.10f
        }
        buildSmoothPolarPath(pathB, cx, cy, baseR * 1.04f, maxAmp * 0.78f, pts, -tSec * 0.35f) { i ->
            val idx = (((pts - 1 - i) % (pts / 2)).toFloat() / (pts / 2) * (bars.size - 1)).toInt().coerceIn(0, bars.lastIndex)
            bars[idx] * 0.85f + cos(i * 0.4 - tSec * 1.8).toFloat() * 0.10f
        }

        // Translucent aurora glow fill inside primary spline
        fillPaint.shader = RadialGradient(
            cx, cy, (baseR + maxAmp).coerceAtLeast(10f),
            intArrayOf(Color.TRANSPARENT, withAlpha(primary, 55), withAlpha(secondary, 105)),
            floatArrayOf(0.55f, 0.82f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(pathA, fillPaint)

        // Wide neon outer halo
        glowPaint.shader = null
        glowPaint.color = withAlpha(primary, 95)
        glowPaint.strokeWidth = baseStroke * 3.0f
        canvas.drawPath(pathA, glowPaint)

        glowPaint.color = withAlpha(secondary, 80)
        glowPaint.strokeWidth = baseStroke * 2.2f
        canvas.drawPath(pathB, glowPaint)

        // Crisp luminous ribbon strokes
        strokePaint.shader = LinearGradient(cx - baseR, cy - baseR, cx + baseR, cy + baseR, primary, secondary, Shader.TileMode.CLAMP)
        strokePaint.strokeWidth = baseStroke * 1.05f
        canvas.drawPath(pathA, strokePaint)

        strokePaint.shader = null
        strokePaint.color = withAlpha(Color.WHITE, 220)
        strokePaint.strokeWidth = (baseStroke * 0.48f).coerceAtLeast(1.5f)
        canvas.drawPath(pathB, strokePaint)
    }

    // 5. SHOCKWAVE: Concentric expanding sonic ripples + rotating glowing radar arcs + outer tick dial
    private fun drawShockwave(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        photoRadius: Float,
        minDim: Float,
        heightFactor: Float,
        baseStroke: Float,
        primary: Int,
        secondary: Int,
        spectrum: AudioSpectrumFrame,
        bassSens: Float,
        tSec: Float
    ) {
        val baseR = photoRadius * 1.08f
        val bass = (spectrum.bass * bassSens).coerceIn(0f, 1.3f)
        val maxExpand = minDim * 0.25f * heightFactor

        // Expanding sonic ripples
        val phase = (tSec * 0.58f) % 1f
        for (ring in 0..4) {
            val f = (phase + ring * 0.20f) % 1f
            val r = baseR + f * maxExpand + bass * minDim * 0.04f
            val alpha = ((1f - f).pow(1.4f) * (120 + bass * 135)).toInt().coerceIn(0, 235)
            val col = if (ring % 2 == 0) primary else secondary

            glowPaint.shader = null
            glowPaint.color = withAlpha(col, (alpha * 0.45f).toInt())
            glowPaint.strokeWidth = (baseStroke * (2.6f - f * 1.4f)).coerceAtLeast(2f)
            canvas.drawCircle(cx, cy, r, glowPaint)

            strokePaint.shader = null
            strokePaint.color = withAlpha(col, alpha)
            strokePaint.strokeWidth = (baseStroke * (1.1f - f * 0.55f)).coerceAtLeast(1.5f)
            canvas.drawCircle(cx, cy, r, strokePaint)
        }

        // Rotating radar energy sweeps
        val sweepR = baseR + minDim * (0.06f + bass * 0.055f) * heightFactor
        arcRect.set(cx - sweepR, cy - sweepR, cx + sweepR, cy + sweepR)
        val rotDeg = (tSec * 68f) % 360f
        strokePaint.shader = null
        strokePaint.color = Color.WHITE
        strokePaint.strokeWidth = baseStroke * 0.85f
        for (a in 0..2) {
            canvas.drawArc(arcRect, rotDeg + a * 120f, 38f + bass * 28f, false, strokePaint)
        }

        // Fine precision tick dial around outer edge
        val tickR = baseR + maxExpand * 0.46f
        val ticks = 36
        for (i in 0 until ticks) {
            val ang = (i.toFloat() / ticks) * 2.0 * PI - tSec * 0.25
            val amp = spectrum.bars[(i * spectrum.bars.size / ticks).coerceIn(0, spectrum.bars.lastIndex)]
            val len = minDim * (0.012f + amp * 0.032f * heightFactor)
            strokePaint.color = withAlpha(if (i % 3 == 0) secondary else primary, 175)
            strokePaint.strokeWidth = (baseStroke * 0.55f).coerceAtLeast(1.5f)
            canvas.drawLine(
                cx + cos(ang).toFloat() * tickR,
                cy + sin(ang).toFloat() * tickR,
                cx + cos(ang).toFloat() * (tickR + len),
                cy + sin(ang).toFloat() * (tickR + len),
                strokePaint
            )
        }
    }

    // 6. CRYSTAL PRISM: Rotating morphing geometric facets (hexagon + octagon) with glowing crystal nodes
    private fun drawCrystalPrism(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        photoRadius: Float,
        minDim: Float,
        heightFactor: Float,
        baseStroke: Float,
        primary: Int,
        secondary: Int,
        spectrum: AudioSpectrumFrame,
        tSec: Float
    ) {
        val baseR = photoRadius * 1.18f
        val maxAmp = minDim * 0.14f * heightFactor
        val bars = spectrum.bars

        val configs = listOf(
            Triple(6, tSec * 0.30f, 1.08f),
            Triple(8, -tSec * 0.22f + 0.39f, 0.96f),
            Triple(6, tSec * 0.14f + 0.52f, 1.24f)
        )

        configs.forEachIndexed { layerIdx, (sides, rot, radiusMul) ->
            pathA.reset()
            val xs = FloatArray(sides)
            val ys = FloatArray(sides)
            for (v in 0 until sides) {
                val band = ((v * 5 + layerIdx * 7) % bars.size)
                val amp = (bars[band] * 0.8f + spectrum.bass * 0.35f).coerceIn(0.08f, 1.2f)
                val ang = (v.toFloat() / sides) * 2.0 * PI + rot
                val r = baseR * radiusMul + amp * maxAmp * (if (layerIdx == 2) 0.65f else 1f)
                xs[v] = cx + cos(ang).toFloat() * r
                ys[v] = cy + sin(ang).toFloat() * r
                if (v == 0) pathA.moveTo(xs[v], ys[v]) else pathA.lineTo(xs[v], ys[v])
            }
            pathA.close()

            val col = when (layerIdx) {
                0 -> primary
                1 -> secondary
                else -> lerpColor(primary, Color.WHITE, 0.35f)
            }

            // Faceted translucent glass fill
            fillPaint.shader = null
            fillPaint.color = withAlpha(col, if (layerIdx == 0) 42 else 26)
            canvas.drawPath(pathA, fillPaint)

            // Outer prism glow
            glowPaint.shader = null
            glowPaint.color = withAlpha(col, 85)
            glowPaint.strokeWidth = baseStroke * 2.4f
            canvas.drawPath(pathA, glowPaint)

            // Crisp prism edge
            strokePaint.shader = null
            strokePaint.color = withAlpha(col, if (layerIdx == 2) 190 else 245)
            strokePaint.strokeWidth = (baseStroke * (if (layerIdx == 2) 0.55f else 0.9f)).coerceAtLeast(1.8f)
            canvas.drawPath(pathA, strokePaint)

            // Luminous diamond vertex nodes on primary layer
            if (layerIdx < 2) {
                for (v in 0 until sides) {
                    dotPaint.color = Color.WHITE
                    canvas.drawCircle(xs[v], ys[v], (baseStroke * 0.72f).coerceAtLeast(2.8f), dotPaint)
                }
            }
        }
    }

    // 7. ARC REACTOR: Concentric segmented glowing HUD / Vinyl arcs rotating across frequency bands
    private fun drawArcReactor(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        photoRadius: Float,
        minDim: Float,
        heightFactor: Float,
        baseStroke: Float,
        primary: Int,
        secondary: Int,
        spectrum: AudioSpectrumFrame,
        tSec: Float
    ) {
        val tracks = 5
        val gap = minDim * 0.036f * heightFactor
        val baseR = photoRadius * 1.12f

        for (t in 0 until tracks) {
            val bandEnergy = when (t) {
                0 -> spectrum.bass
                1 -> (spectrum.bass + spectrum.mid) * 0.5f
                2 -> spectrum.mid
                3 -> (spectrum.mid + spectrum.high) * 0.5f
                else -> spectrum.high
            }.coerceIn(0.08f, 1.1f)

            val r = baseR + t * gap + bandEnergy * minDim * 0.018f * heightFactor
            arcRect.set(cx - r, cy - r, cx + r, cy + r)
            val segments = 3 + (t % 3)
            val dir = if (t % 2 == 0) 1f else -1f
            val baseAngle = (tSec * (32f + t * 14f) * dir + t * 47f) % 360f
            val sweepPerSeg = (360f / segments) * (0.42f + bandEnergy * 0.36f)
            val col = lerpColor(primary, secondary, t.toFloat() / (tracks - 1))

            for (s in 0 until segments) {
                val startDeg = baseAngle + s * (360f / segments)
                glowPaint.shader = null
                glowPaint.color = withAlpha(col, 80)
                glowPaint.strokeWidth = baseStroke * (2.6f - t * 0.25f).coerceAtLeast(3f)
                canvas.drawArc(arcRect, startDeg, sweepPerSeg, false, glowPaint)

                strokePaint.shader = null
                strokePaint.color = col
                strokePaint.strokeWidth = baseStroke * (1.15f - t * 0.12f).coerceAtLeast(2f)
                canvas.drawArc(arcRect, startDeg, sweepPerSeg, false, strokePaint)

                // Hot inner specular arc highlight on bass/mid tracks
                if (t < 2) {
                    strokePaint.color = withAlpha(Color.WHITE, 190)
                    strokePaint.strokeWidth = (baseStroke * 0.35f).coerceAtLeast(1.2f)
                    canvas.drawArc(arcRect, startDeg + 4f, (sweepPerSeg - 8f).coerceAtLeast(4f), false, strokePaint)
                }
            }
        }
    }

    // 8. AURORA SILK (Waveform): 3 layered silky Siri-like translucent cubic Bézier aurora ribbons
    private fun drawAuroraSilk(
        canvas: Canvas,
        w: Float,
        h: Float,
        posYFrac: Float,
        minDim: Float,
        heightFactor: Float,
        baseStroke: Float,
        primary: Int,
        secondary: Int,
        spectrum: AudioSpectrumFrame,
        tSec: Float
    ) {
        val midY = h * posYFrac.coerceIn(0.22f, 0.88f)
        val maxAmp = minDim * 0.15f * heightFactor
        val bars = spectrum.bars
        val samples = 44

        val layerColors = intArrayOf(
            lerpColor(primary, secondary, 0.7f),
            primary,
            lerpColor(secondary, Color.WHITE, 0.35f)
        )

        for (layer in 0..2) {
            val phaseShift = layer * 1.45f + tSec * (2.2f + layer * 0.55f)
            val ampMul = when (layer) {
                0 -> 1.0f
                1 -> 0.82f
                else -> 0.58f
            }
            val xs = FloatArray(samples)
            val ys = FloatArray(samples)

            for (i in 0 until samples) {
                val u = i.toFloat() / (samples - 1)
                // Smooth bell-curve taper at left and right edges so ribbons float gracefully
                val envelope = sin(u * PI).toFloat().pow(1.25f)
                val bandIdx = (u * (bars.size - 1)).toInt().coerceIn(0, bars.lastIndex)
                val wfIdx = (u * (spectrum.waveform.size - 1)).toInt().coerceIn(0, spectrum.waveform.lastIndex)
                val waveVal = sin((u * 9.0 + phaseShift).toDouble()).toFloat() * (0.28f + bars[bandIdx] * 0.92f) +
                    spectrum.waveform[wfIdx] * 0.35f
                xs[i] = w * (0.04f + u * 0.92f)
                ys[i] = midY + waveVal * maxAmp * ampMul * envelope
            }

            // Build smooth quadratic spline ribbon
            pathA.reset()
            pathA.moveTo(xs[0], ys[0])
            for (i in 1 until samples - 1) {
                val mx = (xs[i] + xs[i + 1]) * 0.5f
                val my = (ys[i] + ys[i + 1]) * 0.5f
                pathA.quadTo(xs[i], ys[i], mx, my)
            }
            pathA.lineTo(xs.last(), ys.last())

            // Closed filled translucent silk ribbon (mirrored slightly below baseline)
            pathB.reset()
            pathB.set(pathA)
            pathB.lineTo(xs.last(), midY)
            pathB.lineTo(xs.first(), midY)
            pathB.close()

            fillPaint.shader = LinearGradient(
                0f, midY - maxAmp, 0f, midY + maxAmp,
                intArrayOf(
                    withAlpha(layerColors[layer], if (layer == 2) 115 else 85),
                    withAlpha(layerColors[layer], 16),
                    withAlpha(layerColors[layer], if (layer == 2) 95 else 65)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(pathB, fillPaint)

            // Soft aurora glow stroke
            glowPaint.shader = null
            glowPaint.color = withAlpha(layerColors[layer], 85)
            glowPaint.strokeWidth = baseStroke * 2.5f
            canvas.drawPath(pathA, glowPaint)

            // Crisp silk crest line
            strokePaint.shader = LinearGradient(0f, midY, w, midY, primary, secondary, Shader.TileMode.CLAMP)
            strokePaint.strokeWidth = (baseStroke * (if (layer == 2) 0.7f else 0.9f)).coerceAtLeast(1.8f)
            canvas.drawPath(pathA, strokePaint)
        }
    }

    // 9. GLASS BARS (Linear): Rounded pill glass bars + luminous floating peak dots + mirror reflection
    private fun drawGlassBars(
        canvas: Canvas,
        w: Float,
        h: Float,
        posYFrac: Float,
        minDim: Float,
        heightFactor: Float,
        thickScale: Float,
        primary: Int,
        secondary: Int,
        spectrum: AudioSpectrumFrame
    ) {
        val count = 34
        val marginX = w * 0.07f
        val usableW = w - marginX * 2f
        val slotW = usableW / count
        val barW = (slotW * (0.48f + (thickScale - 0.5f) * 0.22f)).coerceIn(3f, slotW * 0.82f)
        val baseY = h * posYFrac.coerceIn(0.26f, 0.86f)
        val maxH = minDim * 0.23f * heightFactor

        // Subtle glowing horizon floor
        strokePaint.shader = LinearGradient(marginX, baseY, w - marginX, baseY, Color.TRANSPARENT, withAlpha(primary, 140), Shader.TileMode.MIRROR)
        strokePaint.strokeWidth = 2f
        canvas.drawLine(marginX, baseY + 2f, w - marginX, baseY + 2f, strokePaint)

        for (i in 0 until count) {
            val srcIdx = ((i.toFloat() / count) * spectrum.bars.size).toInt().coerceIn(0, spectrum.bars.lastIndex)
            val amp = spectrum.bars[srcIdx].coerceIn(0.05f, 1f)
            val barH = max(barW, amp * maxH)
            val cx = marginX + i * slotW + slotW * 0.5f
            val col = lerpColor(primary, secondary, i.toFloat() / (count - 1))

            // Main frosted glass pill bar
            barRect.set(cx - barW / 2f, baseY - barH, cx + barW / 2f, baseY)
            fillPaint.shader = LinearGradient(
                cx, baseY - barH, cx, baseY,
                withAlpha(lerpColor(col, Color.WHITE, 0.22f), 240),
                withAlpha(col, 130),
                Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(barRect, barW / 2f, barW / 2f, fillPaint)

            // Specular hairline glass edge on each pill
            strokePaint.shader = null
            strokePaint.color = withAlpha(Color.WHITE, 90)
            strokePaint.strokeWidth = 1.2f
            canvas.drawRoundRect(barRect, barW / 2f, barW / 2f, strokePaint)

            // Subtle reflection below floor
            val reflH = barH * 0.30f
            barRect.set(cx - barW / 2f, baseY + 5f, cx + barW / 2f, baseY + 5f + reflH)
            fillPaint.shader = LinearGradient(
                cx, baseY + 5f, cx, baseY + 5f + reflH,
                withAlpha(col, 72),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(barRect, barW / 2f, barW / 2f, fillPaint)

            // Floating luminous peak dot hovering above bar
            val dotY = baseY - barH - barW * 1.15f
            dotPaint.shader = null
            dotPaint.color = withAlpha(Color.WHITE, (140 + amp * 115).toInt())
            canvas.drawCircle(cx, dotY, (barW * 0.40f).coerceAtLeast(2.2f), dotPaint)
        }
    }

    // 10. SYMMETRY (Mirror): Center-weighted diamond symmetrical bars + glowing center laser beam
    private fun drawSymmetry(
        canvas: Canvas,
        w: Float,
        h: Float,
        posYFrac: Float,
        minDim: Float,
        heightFactor: Float,
        thickScale: Float,
        primary: Int,
        secondary: Int,
        spectrum: AudioSpectrumFrame
    ) {
        val count = 42
        val marginX = w * 0.06f
        val usableW = w - marginX * 2f
        val slotW = usableW / count
        val barW = (slotW * (0.48f + (thickScale - 0.5f) * 0.2f)).coerceIn(3f, slotW * 0.8f)
        val midY = h * posYFrac.coerceIn(0.22f, 0.88f)
        val maxHalf = minDim * 0.16f * heightFactor

        // Glowing central laser horizon
        glowPaint.shader = null
        glowPaint.color = withAlpha(primary, 95)
        glowPaint.strokeWidth = 8f
        canvas.drawLine(marginX, midY, w - marginX, midY, glowPaint)
        strokePaint.shader = null
        strokePaint.color = withAlpha(Color.WHITE, 210)
        strokePaint.strokeWidth = 2f
        canvas.drawLine(marginX, midY, w - marginX, midY, strokePaint)

        val halfCount = count / 2
        for (i in 0 until count) {
            val distFromCenter = abs(i - halfCount + 0.5f) / halfCount
            val srcIdx = (distFromCenter * (spectrum.bars.size - 1)).toInt().coerceIn(0, spectrum.bars.lastIndex)
            val diamondWeight = (1.12f - distFromCenter * 0.55f).coerceIn(0.35f, 1.12f)
            val amp = (spectrum.bars[srcIdx] * diamondWeight).coerceIn(0.05f, 1.05f)
            val halfH = max(barW * 0.7f, amp * maxHalf)
            val cx = marginX + i * slotW + slotW * 0.5f
            val col = lerpColor(primary, secondary, distFromCenter)

            barRect.set(cx - barW / 2f, midY - halfH, cx + barW / 2f, midY + halfH)
            fillPaint.shader = LinearGradient(
                cx, midY - halfH, cx, midY + halfH,
                intArrayOf(col, Color.WHITE, col),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(barRect, barW / 2f, barW / 2f, fillPaint)
        }
    }

    // 11. LED BLOCKS: Crisp segmented club/hi-fi LED columns with hot top peak segments
    private fun drawLedBlocks(
        canvas: Canvas,
        w: Float,
        h: Float,
        posYFrac: Float,
        minDim: Float,
        heightFactor: Float,
        primary: Int,
        secondary: Int,
        spectrum: AudioSpectrumFrame
    ) {
        val cols = 24
        val maxSegments = 12
        val marginX = w * 0.08f
        val usableW = w - marginX * 2f
        val colStep = usableW / cols
        val blockW = (colStep * 0.72f).coerceAtLeast(5f)
        val totalH = minDim * 0.24f * heightFactor
        val segStep = totalH / maxSegments
        val blockH = (segStep * 0.66f).coerceAtLeast(3f)
        val baseY = h * posYFrac.coerceIn(0.28f, 0.88f)
        val corner = (blockH * 0.35f).coerceAtLeast(2f)

        for (c in 0 until cols) {
            val srcIdx = ((c.toFloat() / cols) * spectrum.bars.size).toInt().coerceIn(0, spectrum.bars.lastIndex)
            val amp = spectrum.bars[srcIdx].coerceIn(0.06f, 1f)
            val litCount = (amp * maxSegments).toInt().coerceIn(1, maxSegments)
            val cx = marginX + c * colStep + colStep * 0.5f

            for (s in 0 until maxSegments) {
                val yBot = baseY - s * segStep
                val yTop = yBot - blockH
                barRect.set(cx - blockW / 2f, yTop, cx + blockW / 2f, yBot)

                if (s < litCount) {
                    val frac = s.toFloat() / (maxSegments - 1)
                    val segColor = when {
                        s == litCount - 1 && litCount >= maxSegments - 2 -> Color.WHITE
                        else -> lerpColor(primary, secondary, frac)
                    }
                    fillPaint.shader = null
                    fillPaint.color = segColor
                    canvas.drawRoundRect(barRect, corner, corner, fillPaint)

                    // Subtle neon glow around hottest top block
                    if (s == litCount - 1) {
                        glowPaint.shader = null
                        glowPaint.color = withAlpha(segColor, 95)
                        glowPaint.strokeWidth = blockH * 0.65f
                        canvas.drawRoundRect(barRect, corner, corner, glowPaint)
                    }
                } else {
                    // Dim unlit glass matrix cell for authentic hardware LED deck feel
                    fillPaint.shader = null
                    fillPaint.color = Color.argb(26, 255, 255, 255)
                    canvas.drawRoundRect(barRect, corner, corner, fillPaint)
                }
            }
        }
    }

    // 12. SONIC HELIX: Intertwining double-helix sine strands connected by glowing vertical rungs & pearls
    private fun drawSonicHelix(
        canvas: Canvas,
        w: Float,
        h: Float,
        posYFrac: Float,
        minDim: Float,
        heightFactor: Float,
        baseStroke: Float,
        primary: Int,
        secondary: Int,
        spectrum: AudioSpectrumFrame,
        tSec: Float
    ) {
        val nodes = 30
        val marginX = w * 0.06f
        val usableW = w - marginX * 2f
        val midY = h * posYFrac.coerceIn(0.22f, 0.88f)
        val maxAmp = minDim * 0.13f * heightFactor

        val xs = FloatArray(nodes)
        val y1 = FloatArray(nodes)
        val y2 = FloatArray(nodes)

        for (i in 0 until nodes) {
            val u = i.toFloat() / (nodes - 1)
            val env = sin(u * PI).toFloat().pow(0.75f)
            val bandIdx = (u * (spectrum.bars.size - 1)).toInt().coerceIn(0, spectrum.bars.lastIndex)
            val amp = (0.30f + spectrum.bars[bandIdx] * 0.90f) * maxAmp * env
            val phase = u * 4.2 * PI + tSec * 2.6
            xs[i] = marginX + u * usableW
            y1[i] = midY + sin(phase).toFloat() * amp
            y2[i] = midY + sin(phase + PI).toFloat() * amp
        }

        // Connecting vertical rungs between the two DNA strands
        for (i in 0 until nodes) {
            val col = lerpColor(primary, secondary, i.toFloat() / (nodes - 1))
            strokePaint.shader = null
            strokePaint.color = withAlpha(col, 130)
            strokePaint.strokeWidth = (baseStroke * 0.45f).coerceAtLeast(1.5f)
            canvas.drawLine(xs[i], y1[i], xs[i], y2[i], strokePaint)
        }

        // Strand A and Strand B smooth spline curves
        buildSmoothLinePath(pathA, xs, y1)
        buildSmoothLinePath(pathB, xs, y2)

        glowPaint.shader = null
        glowPaint.color = withAlpha(primary, 95)
        glowPaint.strokeWidth = baseStroke * 2.4f
        canvas.drawPath(pathA, glowPaint)

        glowPaint.color = withAlpha(secondary, 95)
        glowPaint.strokeWidth = baseStroke * 2.4f
        canvas.drawPath(pathB, glowPaint)

        strokePaint.shader = null
        strokePaint.color = primary
        strokePaint.strokeWidth = baseStroke * 0.95f
        canvas.drawPath(pathA, strokePaint)

        strokePaint.color = secondary
        strokePaint.strokeWidth = baseStroke * 0.95f
        canvas.drawPath(pathB, strokePaint)

        // Glowing pearls at every helix node
        val pearlR = (baseStroke * 0.72f).coerceAtLeast(3f)
        for (i in 0 until nodes step 2) {
            dotPaint.shader = null
            dotPaint.color = Color.WHITE
            canvas.drawCircle(xs[i], y1[i], pearlR, dotPaint)
            dotPaint.color = lerpColor(secondary, Color.WHITE, 0.5f)
            canvas.drawCircle(xs[i], y2[i], pearlR * 0.85f, dotPaint)
        }
    }

    // 13. NEON PEAKS: 3-layer glowing mountain-ridge frequency landscapes + summit sparks + reflection
    private fun drawNeonPeaks(
        canvas: Canvas,
        w: Float,
        h: Float,
        posYFrac: Float,
        minDim: Float,
        heightFactor: Float,
        baseStroke: Float,
        primary: Int,
        secondary: Int,
        spectrum: AudioSpectrumFrame,
        tSec: Float
    ) {
        val marginX = w * 0.04f
        val usableW = w - marginX * 2f
        val baseY = h * posYFrac.coerceIn(0.28f, 0.88f)
        val maxPeakH = minDim * 0.24f * heightFactor
        val points = 28

        for (layer in 0..2) {
            val scale = when (layer) {
                0 -> 1.0f
                1 -> 0.74f
                else -> 0.48f
            }
            val shift = layer * 5
            val ridgeColor = when (layer) {
                0 -> lerpColor(primary, secondary, 0.45f)
                1 -> primary
                else -> secondary
            }

            pathA.reset()
            pathB.reset()
            pathB.moveTo(marginX, baseY)

            for (i in 0 until points) {
                val u = i.toFloat() / (points - 1)
                val env = sin(u * PI).toFloat().pow(0.85f)
                val band = ((i + shift) * spectrum.bars.size / points) % spectrum.bars.size
                val jitter = (sin((i * 1.3 + tSec * (1.2 + layer * 0.4)).toDouble()).toFloat() * 0.10f + 0.10f)
                val amp = (spectrum.bars[band] + jitter).coerceIn(0.05f, 1.15f)
                val x = marginX + u * usableW
                val y = baseY - amp * maxPeakH * scale * env

                if (i == 0) pathA.moveTo(x, y) else pathA.lineTo(x, y)
                pathB.lineTo(x, y)

                // Summit star spark on highest front peaks
                if (layer == 1 && amp * env > 0.45f && i % 3 == 0) {
                    dotPaint.shader = null
                    dotPaint.color = Color.WHITE
                    canvas.drawCircle(x, y, (baseStroke * 0.65f).coerceAtLeast(2.5f), dotPaint)
                }
            }
            pathB.lineTo(w - marginX, baseY)
            pathB.close()

            fillPaint.shader = LinearGradient(
                0f, baseY - maxPeakH * scale, 0f, baseY,
                withAlpha(ridgeColor, if (layer == 0) 65 else if (layer == 1) 110 else 140),
                withAlpha(ridgeColor, 12),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(pathB, fillPaint)

            glowPaint.shader = null
            glowPaint.color = withAlpha(ridgeColor, 85)
            glowPaint.strokeWidth = baseStroke * 2.2f
            canvas.drawPath(pathA, glowPaint)

            strokePaint.shader = null
            strokePaint.color = if (layer == 2) Color.WHITE else ridgeColor
            strokePaint.strokeWidth = (baseStroke * 0.72f).coerceAtLeast(1.6f)
            canvas.drawPath(pathA, strokePaint)
        }

        // Crisp neon horizon line
        strokePaint.shader = LinearGradient(marginX, baseY, w - marginX, baseY, Color.TRANSPARENT, primary, Shader.TileMode.MIRROR)
        strokePaint.strokeWidth = 2.5f
        canvas.drawLine(marginX, baseY, w - marginX, baseY, strokePaint)
    }

    // 14. STARDUST: Flowing audio-reactive ribbon surrounded by rising luminous bokeh particles & sparks
    private fun drawStardust(
        canvas: Canvas,
        w: Float,
        h: Float,
        posYFrac: Float,
        minDim: Float,
        heightFactor: Float,
        baseStroke: Float,
        primary: Int,
        secondary: Int,
        spectrum: AudioSpectrumFrame,
        tSec: Float
    ) {
        val midY = h * posYFrac.coerceIn(0.24f, 0.86f)
        val marginX = w * 0.05f
        val usableW = w - marginX * 2f
        val maxAmp = minDim * 0.13f * heightFactor
        val samples = 48

        val xs = FloatArray(samples)
        val ys = FloatArray(samples)
        for (i in 0 until samples) {
            val u = i.toFloat() / (samples - 1)
            val env = sin(u * PI).toFloat().pow(0.8f)
            val band = (u * (spectrum.bars.size - 1)).toInt().coerceIn(0, spectrum.bars.lastIndex)
            val wf = spectrum.waveform[(u * (spectrum.waveform.size - 1)).toInt().coerceIn(0, spectrum.waveform.lastIndex)]
            xs[i] = marginX + u * usableW
            ys[i] = midY + (wf * 0.65f + sin((u * 8.0 + tSec * 2.4).toDouble()).toFloat() * spectrum.bars[band] * 0.75f) * maxAmp * env
        }
        buildSmoothLinePath(pathA, xs, ys)

        // Glowing central stardust stream
        glowPaint.shader = null
        glowPaint.color = withAlpha(primary, 95)
        glowPaint.strokeWidth = baseStroke * 3.0f
        canvas.drawPath(pathA, glowPaint)

        strokePaint.shader = LinearGradient(marginX, midY, w - marginX, midY, primary, secondary, Shader.TileMode.CLAMP)
        strokePaint.strokeWidth = baseStroke * 0.9f
        canvas.drawPath(pathA, strokePaint)

        // Deterministic audio-reactive rising bokeh particles & sparks (zero random flicker!)
        val particleCount = 46
        for (p in 0 until particleCount) {
            val seed = p * 1.6180339f
            val u = ((p.toFloat() / particleCount) + sin(seed.toDouble()).toFloat() * 0.04f).coerceIn(0.03f, 0.97f)
            val life = ((tSec * (0.28f + (p % 5) * 0.07f) + seed) % 1f)
            val bandIdx = (u * (spectrum.bars.size - 1)).toInt().coerceIn(0, spectrum.bars.lastIndex)
            val amp = spectrum.bars[bandIdx]
            val dir = if (p % 2 == 0) -1f else 1f
            val rise = life * minDim * (0.14f + amp * 0.16f + spectrum.bass * 0.08f) * heightFactor
            val px = marginX + u * usableW + sin((tSec * 1.8 + p).toDouble()).toFloat() * minDim * 0.015f
            val py = midY + dir * rise
            val fade = sin(life * PI).toFloat().coerceIn(0f, 1f)
            val radius = (minDim * (0.0045f + (p % 4) * 0.0022f + amp * 0.008f)).coerceAtLeast(2f)
            val col = if (p % 3 == 0) Color.WHITE else lerpColor(primary, secondary, u)

            // Soft bokeh glow
            dotPaint.shader = RadialGradient(
                px, py, (radius * 2.8f).coerceAtLeast(3f),
                intArrayOf(withAlpha(col, (fade * (130 + amp * 125)).toInt()), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(px, py, radius * 2.8f, dotPaint)

            // Crisp spark core
            dotPaint.shader = null
            dotPaint.color = withAlpha(Color.WHITE, (fade * 230).toInt())
            canvas.drawCircle(px, py, radius * 0.55f, dotPaint)
        }
    }

    // 15. SILK DOTS (Minimal): Refined floating micro-capsules & glowing beads along a graceful harmonic curve
    private fun drawSilkDots(
        canvas: Canvas,
        w: Float,
        h: Float,
        posYFrac: Float,
        minDim: Float,
        heightFactor: Float,
        baseStroke: Float,
        primary: Int,
        secondary: Int,
        spectrum: AudioSpectrumFrame,
        tSec: Float
    ) {
        val count = 30
        val marginX = w * 0.09f
        val usableW = w - marginX * 2f
        val step = usableW / count
        val midY = h * posYFrac.coerceIn(0.22f, 0.90f)
        val maxTravel = minDim * 0.12f * heightFactor

        for (i in 0 until count) {
            val u = i.toFloat() / (count - 1)
            val srcIdx = (u * (spectrum.bars.size - 1)).toInt().coerceIn(0, spectrum.bars.lastIndex)
            val amp = spectrum.bars[srcIdx].coerceIn(0.05f, 1f)
            val curveOffset = sin((u * PI * 2.0 + tSec * 1.4)).toFloat() * minDim * 0.018f
            val x = marginX + i * step + step * 0.5f
            val cy = midY + curveOffset
            val halfPill = max(baseStroke * 0.55f, amp * maxTravel * 0.72f)
            val col = lerpColor(primary, secondary, u)

            // Delicate vertical silk filament
            strokePaint.shader = null
            strokePaint.color = withAlpha(col, 195)
            strokePaint.strokeWidth = (baseStroke * 0.55f).coerceAtLeast(2f)
            canvas.drawLine(x, cy - halfPill, x, cy + halfPill, strokePaint)

            // Twin glowing pearl caps top & bottom
            val dotR = (baseStroke * 0.62f).coerceAtLeast(2.5f)
            dotPaint.shader = null
            dotPaint.color = Color.WHITE
            canvas.drawCircle(x, cy - halfPill - dotR * 1.5f, dotR * 0.85f, dotPaint)
            dotPaint.color = withAlpha(col, 210)
            canvas.drawCircle(x, cy + halfPill + dotR * 1.5f, dotR * 0.75f, dotPaint)
        }
    }

    private fun buildSmoothPolarPath(
        path: Path,
        cx: Float,
        cy: Float,
        baseR: Float,
        maxAmp: Float,
        pts: Int,
        rotOffset: Float,
        ampAt: (Int) -> Float
    ) {
        val xs = FloatArray(pts)
        val ys = FloatArray(pts)
        for (i in 0 until pts) {
            val ang = (i.toFloat() / pts) * 2.0 * PI + rotOffset
            val r = baseR + ampAt(i).coerceIn(-0.15f, 1.3f) * maxAmp
            xs[i] = cx + cos(ang).toFloat() * r
            ys[i] = cy + sin(ang).toFloat() * r
        }
        path.reset()
        val startX = (xs[pts - 1] + xs[0]) * 0.5f
        val startY = (ys[pts - 1] + ys[0]) * 0.5f
        path.moveTo(startX, startY)
        for (i in 0 until pts) {
            val next = (i + 1) % pts
            val mx = (xs[i] + xs[next]) * 0.5f
            val my = (ys[i] + ys[next]) * 0.5f
            path.quadTo(xs[i], ys[i], mx, my)
        }
        path.close()
    }

    private fun buildSmoothLinePath(path: Path, xs: FloatArray, ys: FloatArray) {
        path.reset()
        if (xs.isEmpty()) return
        path.moveTo(xs[0], ys[0])
        for (i in 1 until xs.size - 1) {
            val mx = (xs[i] + xs[i + 1]) * 0.5f
            val my = (ys[i] + ys[i + 1]) * 0.5f
            path.quadTo(xs[i], ys[i], mx, my)
        }
        path.lineTo(xs.last(), ys.last())
    }

    private fun lerpColor(a: Int, b: Int, t: Float): Int {
        val f = t.coerceIn(0f, 1f)
        val ar = Color.red(a); val ag = Color.green(a); val ab = Color.blue(a)
        val br = Color.red(b); val bg = Color.green(b); val bb = Color.blue(b)
        return Color.rgb(
            (ar + (br - ar) * f).toInt().coerceIn(0, 255),
            (ag + (bg - ag) * f).toInt().coerceIn(0, 255),
            (ab + (bb - ab) * f).toInt().coerceIn(0, 255)
        )
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
    }

    companion object {
        /**
         * Gentle, rhythmic preview-only wave used exclusively when the user is browsing
         * visualizer styles before pressing Play, so every style showcases its real aesthetic
         * geometry immediately instead of collapsing into a flat zero line.
         * Live playback and MP4 export always use genuine FFT audio analysis.
         */
        fun buildIdlePreviewSpectrum(timeMs: Long): AudioSpectrumFrame {
            val t = timeMs / 1000.0
            val beatPulse = (0.5 + 0.5 * sin(t * 4.4)).pow(2.4).toFloat()
            val bars = FloatArray(48) { i ->
                val u = i / 47.0
                val lowWeight = (1.0 - u * 0.55)
                val wave1 = 0.5 + 0.5 * sin(t * 3.6 + i * 0.34)
                val wave2 = 0.5 + 0.5 * cos(t * 5.2 - i * 0.21)
                val raw = ((wave1 * 0.55 + wave2 * 0.45) * lowWeight * (0.55 + beatPulse * 0.55)).toFloat()
                raw.coerceIn(0.08f, 0.96f)
            }
            val waveform = FloatArray(64) { i ->
                val u = i / 63.0
                (sin(u * 4.0 * PI + t * 5.5) * 0.55 + sin(u * 9.0 * PI - t * 3.8) * 0.25).toFloat() *
                    (0.55f + beatPulse * 0.45f)
            }
            val bass = (0.36f + beatPulse * 0.52f).coerceIn(0f, 1f)
            val mid = (0.32f + (0.5 + 0.5 * sin(t * 3.1)).toFloat() * 0.38f).coerceIn(0f, 1f)
            val high = (0.24f + (0.5 + 0.5 * cos(t * 4.7)).toFloat() * 0.32f).coerceIn(0f, 1f)
            val energy = (bass * 0.45f + mid * 0.35f + high * 0.20f).coerceIn(0f, 1f)
            return AudioSpectrumFrame(
                bars = bars,
                waveform = waveform,
                bass = bass,
                mid = mid,
                high = high,
                energy = energy,
                isLiveAudio = false
            )
        }
    }
}
