package com.example.feature_visualizer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.core.model.BackgroundMode
import com.example.core.model.ImageMotionMode
import com.example.core.model.LyricsLine
import com.example.core.model.SlideshowTransition
import com.example.core.model.StudioProjectConfig
import com.example.core.model.TextAlignOption
import com.example.core.model.TextAnimationPreset
import com.example.core.model.TextLayer
import com.example.feature_lyrics.LrcParser
import com.example.ui.theme.StudioFont
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Decoded, downsampled bitmap bundle held for a preview or export session so we never
 * decode images per-frame or allocate full-resolution raw bitmaps in RAM.
 */
data class StudioRenderAssets(
    val foregroundPhoto: Bitmap? = null,
    val blurredPhoto: Bitmap? = null,
    val backgroundPhoto: Bitmap? = null,
    val customLogo: Bitmap? = null,
    val slideshowBitmaps: List<Bitmap> = emptyList(),
    val parsedLyrics: List<LyricsLine> = emptyList()
) {
    fun recycleAll() {
        foregroundPhoto?.takeIf { !it.isRecycled }?.recycle()
        blurredPhoto?.takeIf { !it.isRecycled }?.recycle()
        backgroundPhoto?.takeIf { !it.isRecycled }?.recycle()
        customLogo?.takeIf { !it.isRecycled }?.recycle()
        slideshowBitmaps.forEach { if (!it.isRecycled) it.recycle() }
    }
}

object StudioBitmapLoader {
    fun loadBoundedBitmap(context: Context, uriString: String?, maxEdgePx: Int = 1080): Bitmap? {
        if (uriString.isNullOrBlank()) return null
        val uri = Uri.parse(uriString)
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while ((bounds.outWidth / sample) > maxEdgePx * 2 || (bounds.outHeight / sample) > maxEdgePx * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null

            val maxDim = max(decoded.width, decoded.height)
            if (maxDim > maxEdgePx) {
                val scale = maxEdgePx.toFloat() / maxDim.toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                )
                if (scaled !== decoded) decoded.recycle()
                scaled
            } else {
                decoded
            }
        }.getOrNull()
    }

    /**
     * Fast, portable downsampled stack/box blur for blurred-photo backgrounds (API 24+ safe).
     */
    fun createFastBlurredBitmap(source: Bitmap, radius: Int = 10): Bitmap {
        val targetW = 144
        val targetH = ((source.height.toFloat() / source.width.coerceAtLeast(1)) * targetW)
            .toInt().coerceIn(72, 256)
        val small = Bitmap.createScaledBitmap(source, targetW, targetH, true)
        val w = small.width
        val h = small.height
        val pix = IntArray(w * h)
        small.getPixels(pix, 0, w, 0, 0, w, h)
        val out = IntArray(w * h)

        repeat(2) {
            // Horizontal pass
            for (y in 0 until h) {
                var rSum = 0; var gSum = 0; var bSum = 0; var cnt = 0
                for (x in 0 until w) {
                    if (x == 0) {
                        for (k in -radius..radius) {
                            val cx = k.coerceIn(0, w - 1)
                            val c = pix[y * w + cx]
                            rSum += (c shr 16) and 0xFF
                            gSum += (c shr 8) and 0xFF
                            bSum += c and 0xFF
                            cnt++
                        }
                    } else {
                        val removeX = (x - radius - 1).coerceIn(0, w - 1)
                        val addX = (x + radius).coerceIn(0, w - 1)
                        val cRem = pix[y * w + removeX]
                        val cAdd = pix[y * w + addX]
                        rSum += ((cAdd shr 16) and 0xFF) - ((cRem shr 16) and 0xFF)
                        gSum += ((cAdd shr 8) and 0xFF) - ((cRem shr 8) and 0xFF)
                        bSum += (cAdd and 0xFF) - (cRem and 0xFF)
                    }
                    out[y * w + x] = Color.rgb(
                        (rSum / cnt).coerceIn(0, 255),
                        (gSum / cnt).coerceIn(0, 255),
                        (bSum / cnt).coerceIn(0, 255)
                    )
                }
            }
            // Vertical pass
            for (x in 0 until w) {
                var rSum = 0; var gSum = 0; var bSum = 0; var cnt = 0
                for (y in 0 until h) {
                    if (y == 0) {
                        for (k in -radius..radius) {
                            val cy = k.coerceIn(0, h - 1)
                            val c = out[cy * w + x]
                            rSum += (c shr 16) and 0xFF
                            gSum += (c shr 8) and 0xFF
                            bSum += c and 0xFF
                            cnt++
                        }
                    } else {
                        val removeY = (y - radius - 1).coerceIn(0, h - 1)
                        val addY = (y + radius).coerceIn(0, h - 1)
                        val cRem = out[removeY * w + x]
                        val cAdd = out[addY * w + x]
                        rSum += ((cAdd shr 16) and 0xFF) - ((cRem shr 16) and 0xFF)
                        gSum += ((cAdd shr 8) and 0xFF) - ((cRem shr 8) and 0xFF)
                        bSum += (cAdd and 0xFF) - (cRem and 0xFF)
                    }
                    pix[y * w + x] = Color.rgb(
                        (rSum / cnt).coerceIn(0, 255),
                        (gSum / cnt).coerceIn(0, 255),
                        (bSum / cnt).coerceIn(0, 255)
                    )
                }
            }
        }
        small.setPixels(pix, 0, w, 0, 0, w, h)
        return small
    }

    fun loadAssets(context: Context, config: StudioProjectConfig, maxEdgePx: Int = 960): StudioRenderAssets {
        val fg = loadBoundedBitmap(context, config.photoUri, maxEdgePx = min(maxEdgePx, 800))
        val blurred = fg?.let { createFastBlurredBitmap(it) }
        val bg = loadBoundedBitmap(context, config.backgroundImageUri, maxEdgePx = maxEdgePx)
        val logo = loadBoundedBitmap(context, config.customLogoUri, maxEdgePx = 256)
        val slides = config.slideshowItems.mapNotNull { item ->
            loadBoundedBitmap(context, item.imageUri, maxEdgePx = maxEdgePx)
        }
        val lyrics = if (config.lyricsEnabled) LrcParser.parse(config.lyricsLrcText) else emptyList()
        return StudioRenderAssets(
            foregroundPhoto = fg,
            blurredPhoto = blurred,
            backgroundPhoto = bg,
            customLogo = logo,
            slideshowBitmaps = slides,
            parsedLyrics = lyrics
        )
    }
}

/**
 * Unified WYSIWYG Frame Renderer used by BOTH Live Compose Preview and Native MediaCodec MP4 Export.
 */
class StudioFrameRenderer(private val context: Context) {

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val spectrumRenderer = SpectrumStyleRenderer()
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val outlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clipPath = Path()
    private val tempRect = RectF()
    private val srcRect = Rect()
    private val dstRect = RectF()

    fun renderFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        timeMs: Long,
        config: StudioProjectConfig,
        spectrum: AudioSpectrumFrame,
        assets: StudioRenderAssets
    ) {
        val w = width.toFloat()
        val h = height.toFloat()
        val minDim = min(w, h)

        // 1. Background or Slideshow
        if (assets.slideshowBitmaps.isNotEmpty()) {
            drawSlideshowBackground(canvas, w, h, timeMs, config, assets.slideshowBitmaps)
        } else {
            drawBackground(canvas, w, h, config, spectrum, assets)
        }

        // Optional darkening overlay for crisp quote/spectrum legibility
        if (config.backgroundOverlayAlpha > 0.01f) {
            scrimPaint.color = Color.argb((config.backgroundOverlayAlpha.coerceIn(0f, 0.85f) * 255).toInt(), 8, 9, 14)
            canvas.drawRect(0f, 0f, w, h, scrimPaint)
        }

        // 2. Audio-reactive motion math (strictly driven by real FFT bass/energy, zero random jitter)
        val bassDrive = (spectrum.bass * config.bassSensitivity * 1.45f).coerceIn(0f, 1.3f)
        val energyDrive = (spectrum.energy * config.bounceIntensity).coerceIn(0f, 1.2f)
        val phaseRad = (timeMs / 1000f) * config.animationSpeed * 2.2f

        var dynamicScale = 1f
        var offsetX = 0f
        var offsetY = 0f
        var rotationDeg = 0f
        var reactiveGlowBoost = 0f

        when (config.imageMotionMode) {
            ImageMotionMode.BEAT_ZOOM -> {
                dynamicScale = 1f + bassDrive * 0.14f * config.bounceIntensity
                reactiveGlowBoost = bassDrive * 0.45f
            }
            ImageMotionMode.BASS_PULSE -> {
                dynamicScale = 1f + bassDrive * 0.18f * config.bounceIntensity
                reactiveGlowBoost = bassDrive * 0.7f
            }
            ImageMotionMode.SMOOTH_BOUNCE -> {
                offsetY = -bassDrive * minDim * 0.032f * config.bounceIntensity
                dynamicScale = 1f + energyDrive * 0.06f
            }
            ImageMotionMode.SUBTLE_ROTATION -> {
                rotationDeg = (timeMs / 1000f * 14f * config.animationSpeed) % 360f
                dynamicScale = 1f + bassDrive * 0.06f * config.bounceIntensity
            }
            ImageMotionMode.SCALE_PULSE -> {
                dynamicScale = 1f + (sin(phaseRad.toDouble()).toFloat() * 0.025f + energyDrive * 0.10f) * config.bounceIntensity
            }
            ImageMotionMode.GLOW_PULSE -> {
                reactiveGlowBoost = bassDrive * 0.95f + energyDrive * 0.35f
            }
            ImageMotionMode.SUBTLE_SHAKE -> {
                val shakeMag = (bassDrive - 0.35f).coerceAtLeast(0f) * minDim * 0.018f * config.bounceIntensity
                offsetX = sin((phaseRad * 11f).toDouble()).toFloat() * shakeMag
                offsetY = cos((phaseRad * 13f).toDouble()).toFloat() * shakeMag
                dynamicScale = 1f + bassDrive * 0.07f * config.bounceIntensity
            }
            ImageMotionMode.STATIC -> Unit
        }

        val centerX = w * config.photoPosX + offsetX
        val centerY = h * config.photoPosY + offsetY
        val basePhotoRadius = minDim * 0.21f * config.photoScale * dynamicScale

        // 3. Visualizer Spectrum (radial styles orbit behind/around photo; linear/scenic styles sit cleanly at spectrumPosY)
        val isRadialStyle = config.visualizerStyle.isRadial
        if (config.spectrumEnabled && isRadialStyle) {
            spectrumRenderer.draw(canvas, w, h, centerX, centerY, basePhotoRadius, config, spectrum, timeMs)
        }

        // 4. Foreground Photo with rounded corners, border & reactive glow
        val fgBitmap = assets.foregroundPhoto
        if (fgBitmap != null) {
            drawForegroundPhoto(
                canvas = canvas,
                bitmap = fgBitmap,
                cx = centerX,
                cy = centerY,
                radius = basePhotoRadius,
                rotationDeg = rotationDeg,
                glowBoost = reactiveGlowBoost,
                config = config
            )
        }

        // Linear / Wave / Scenic / Particle / Minimal styles rendered cleanly in front of background
        if (config.spectrumEnabled && !isRadialStyle) {
            spectrumRenderer.draw(canvas, w, h, w * 0.5f, h * config.spectrumPosY, basePhotoRadius, config, spectrum, timeMs)
        }

        // 5. Synchronized Lyrics Overlay (when enabled)
        if (config.lyricsEnabled && assets.parsedLyrics.isNotEmpty()) {
            drawLyricsOverlay(canvas, w, h, timeMs + config.audioStartMs, config, assets.parsedLyrics)
        }

        // 6. Multi-layer Text with Bengali shaping & 10 animation presets
        config.textLayers.forEach { layer ->
            drawTextLayer(canvas, w, h, timeMs, layer)
        }

        // 7. Optional Custom Logo & SONORA Watermark
        assets.customLogo?.let { logo ->
            val logoSize = minDim * 0.09f
            val pad = minDim * 0.04f
            dstRect.set(w - pad - logoSize, pad, w - pad, pad + logoSize)
            imagePaint.alpha = 225
            canvas.drawBitmap(logo, null, dstRect, imagePaint)
        }

        if (config.includeWatermark) {
            textPaint.reset()
            textPaint.isAntiAlias = true
            textPaint.typeface = StudioFont.OUTFIT.loadAndroidTypeface(context, bold = true)
            textPaint.textSize = minDim * 0.024f
            textPaint.color = Color.argb(150, 245, 244, 250)
            textPaint.letterSpacing = 0.14f
            val label = "SONORA"
            val tw = textPaint.measureText(label)
            canvas.drawText(label, w - tw - minDim * 0.04f, h - minDim * 0.035f, textPaint)
        }
    }

    private fun drawBackground(
        canvas: Canvas,
        w: Float,
        h: Float,
        config: StudioProjectConfig,
        spectrum: AudioSpectrumFrame,
        assets: StudioRenderAssets
    ) {
        bgPaint.shader = null
        when (config.backgroundMode) {
            BackgroundMode.SOLID -> {
                bgPaint.color = config.backgroundColorArgb.toInt()
                canvas.drawRect(0f, 0f, w, h, bgPaint)
            }
            BackgroundMode.GRADIENT -> {
                bgPaint.shader = LinearGradient(
                    0f, 0f, w * 0.35f, h,
                    config.backgroundColorArgb.toInt(),
                    config.backgroundGradientEndArgb.toInt(),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, bgPaint)
            }
            BackgroundMode.CINEMATIC_DARK -> {
                bgPaint.color = 0xFF0A0B10.toInt()
                canvas.drawRect(0f, 0f, w, h, bgPaint)
                val pulseR = max(w, h) * (0.55f + spectrum.bass * 0.14f)
                bgPaint.shader = RadialGradient(
                    w * 0.5f, h * 0.42f, pulseR.coerceAtLeast(10f),
                    intArrayOf(
                        withAlpha(config.spectrumColorArgb.toInt(), 95),
                        0xFF131522.toInt(),
                        0xFF08090D.toInt()
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, bgPaint)
            }
            BackgroundMode.BUILT_IN_SCENE -> {
                val scene = config.builtInScene
                bgPaint.shader = LinearGradient(
                    0f, 0f, 0f, h,
                    intArrayOf(scene.topColorArgb.toInt(), scene.midColorArgb.toInt(), scene.bottomColorArgb.toInt()),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, bgPaint)
                // Soft ambient aurora orb
                val orbR = max(w, h) * (0.45f + spectrum.energy * 0.1f)
                glowPaint.shader = RadialGradient(
                    w * 0.5f, h * 0.36f, orbR.coerceAtLeast(10f),
                    intArrayOf(withAlpha(scene.accentGlowArgb.toInt(), 85), Color.TRANSPARENT),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, glowPaint)
                glowPaint.shader = null
            }
            BackgroundMode.BLURRED_PHOTO, BackgroundMode.DYNAMIC_ARTWORK -> {
                val bmp = assets.blurredPhoto ?: assets.backgroundPhoto
                if (bmp != null) {
                    drawCenterCropBitmap(canvas, bmp, w, h, 255)
                } else {
                    bgPaint.shader = LinearGradient(
                        0f, 0f, 0f, h,
                        config.backgroundColorArgb.toInt(),
                        config.backgroundGradientEndArgb.toInt(),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(0f, 0f, w, h, bgPaint)
                }
            }
            BackgroundMode.CUSTOM_IMAGE -> {
                val bmp = assets.backgroundPhoto ?: assets.blurredPhoto
                if (bmp != null) {
                    drawCenterCropBitmap(canvas, bmp, w, h, 255)
                } else {
                    bgPaint.color = config.backgroundColorArgb.toInt()
                    canvas.drawRect(0f, 0f, w, h, bgPaint)
                }
            }
        }
        bgPaint.shader = null
    }

    private fun drawSlideshowBackground(
        canvas: Canvas,
        w: Float,
        h: Float,
        timeMs: Long,
        config: StudioProjectConfig,
        bitmaps: List<Bitmap>
    ) {
        val items = config.slideshowItems
        if (bitmaps.isEmpty()) return
        val totalMs = items.sumOf { it.durationMs.coerceAtLeast(1000L) }.coerceAtLeast(1000L)
        val loopedMs = timeMs % totalMs

        var accum = 0L
        var activeIdx = 0
        var localMs = 0L
        var slideDur = 4000L
        for (i in bitmaps.indices) {
            val dur = items.getOrNull(i)?.durationMs?.coerceAtLeast(1000L) ?: 4000L
            if (loopedMs < accum + dur || i == bitmaps.lastIndex) {
                activeIdx = i
                localMs = loopedMs - accum
                slideDur = dur
                break
            }
            accum += dur
        }

        val currentBmp = bitmaps[activeIdx]
        val nextBmp = bitmaps[(activeIdx + 1) % bitmaps.size]
        val transMs = 700L
        val timeLeft = slideDur - localMs

        if (timeLeft < transMs && bitmaps.size > 1 && config.slideshowTransition != SlideshowTransition.NONE) {
            val t = (1f - timeLeft.toFloat() / transMs.toFloat()).coerceIn(0f, 1f)
            when (config.slideshowTransition) {
                SlideshowTransition.CROSSFADE -> {
                    drawCenterCropBitmap(canvas, currentBmp, w, h, 255)
                    drawCenterCropBitmap(canvas, nextBmp, w, h, (t * 255).toInt())
                }
                SlideshowTransition.SLIDE_LEFT -> {
                    canvas.save()
                    canvas.translate(-w * t, 0f)
                    drawCenterCropBitmap(canvas, currentBmp, w, h, 255)
                    canvas.restore()
                    canvas.save()
                    canvas.translate(w * (1f - t), 0f)
                    drawCenterCropBitmap(canvas, nextBmp, w, h, 255)
                    canvas.restore()
                }
                SlideshowTransition.ZOOM_BLEND -> {
                    canvas.save()
                    val s1 = 1f + t * 0.12f
                    canvas.scale(s1, s1, w / 2f, h / 2f)
                    drawCenterCropBitmap(canvas, currentBmp, w, h, ((1f - t) * 255).toInt())
                    canvas.restore()
                    canvas.save()
                    val s2 = 1.08f - t * 0.08f
                    canvas.scale(s2, s2, w / 2f, h / 2f)
                    drawCenterCropBitmap(canvas, nextBmp, w, h, (t * 255).toInt())
                    canvas.restore()
                }
                SlideshowTransition.NONE -> drawCenterCropBitmap(canvas, currentBmp, w, h, 255)
            }
        } else {
            // Subtle Ken Burns gentle drift
            val drift = (localMs.toFloat() / slideDur.toFloat()).coerceIn(0f, 1f)
            canvas.save()
            val scale = 1f + drift * 0.05f
            canvas.scale(scale, scale, w / 2f, h / 2f)
            drawCenterCropBitmap(canvas, currentBmp, w, h, 255)
            canvas.restore()
        }
    }

    private fun drawCenterCropBitmap(canvas: Canvas, bmp: Bitmap, w: Float, h: Float, alpha: Int) {
        if (bmp.isRecycled) return
        val bw = bmp.width.toFloat()
        val bh = bmp.height.toFloat()
        val canvasAspect = w / h.coerceAtLeast(1f)
        val bmpAspect = bw / bh.coerceAtLeast(1f)
        if (bmpAspect > canvasAspect) {
            val cropW = (bh * canvasAspect).toInt()
            val left = ((bw - cropW) / 2f).toInt().coerceAtLeast(0)
            srcRect.set(left, 0, (left + cropW).coerceAtMost(bmp.width), bmp.height)
        } else {
            val cropH = (bw / canvasAspect).toInt()
            val top = ((bh - cropH) / 2f).toInt().coerceAtLeast(0)
            srcRect.set(0, top, bmp.width, (top + cropH).coerceAtMost(bmp.height))
        }
        dstRect.set(0f, 0f, w, h)
        imagePaint.alpha = alpha.coerceIn(0, 255)
        canvas.drawBitmap(bmp, srcRect, dstRect, imagePaint)
    }

    private fun drawForegroundPhoto(
        canvas: Canvas,
        bitmap: Bitmap,
        cx: Float,
        cy: Float,
        radius: Float,
        rotationDeg: Float,
        glowBoost: Float,
        config: StudioProjectConfig
    ) {
        if (bitmap.isRecycled) return
        val glowStrength = (config.photoGlowIntensity + glowBoost).coerceIn(0f, 1.5f)
        if (glowStrength > 0.05f) {
            val glowR = radius * (1.25f + glowStrength * 0.45f)
            glowPaint.shader = RadialGradient(
                cx, cy, glowR.coerceAtLeast(4f),
                intArrayOf(
                    withAlpha(config.spectrumColorArgb.toInt(), (glowStrength * 125).toInt().coerceIn(0, 190)),
                    Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, glowR, glowPaint)
            glowPaint.shader = null
        }

        canvas.save()
        if (rotationDeg != 0f) canvas.rotate(rotationDeg, cx, cy)
        tempRect.set(cx - radius, cy - radius, cx + radius, cy + radius)
        val cornerPx = radius * 2f * config.photoCornerRadiusFraction.coerceIn(0f, 0.5f)

        clipPath.reset()
        clipPath.addRoundRect(tempRect, cornerPx, cornerPx, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clipPath)

        // Center crop square inside tempRect
        val minEdge = min(bitmap.width, bitmap.height)
        val sx = (bitmap.width - minEdge) / 2
        val sy = (bitmap.height - minEdge) / 2
        srcRect.set(sx, sy, sx + minEdge, sy + minEdge)
        imagePaint.alpha = 255
        canvas.drawBitmap(bitmap, srcRect, tempRect, imagePaint)
        canvas.restore()

        if (config.photoBorderWidthDp > 0.2f) {
            borderPaint.color = config.photoBorderColorArgb.toInt()
            borderPaint.strokeWidth = (radius * 0.025f * config.photoBorderWidthDp).coerceAtLeast(1.5f)
            canvas.drawRoundRect(tempRect, cornerPx, cornerPx, borderPaint)
        }
        canvas.restore()
    }


    private fun drawLyricsOverlay(
        canvas: Canvas,
        w: Float,
        h: Float,
        audioTimeMs: Long,
        config: StudioProjectConfig,
        lines: List<LyricsLine>
    ) {
        val activeIdx = LrcParser.activeLineIndex(lines, audioTimeMs).coerceAtLeast(0)
        val minDim = min(w, h)
        val centerY = h * 0.72f
        val maxTextW = (w * 0.84f).toInt().coerceAtLeast(120)

        val entriesToShow = listOf(-1, 0, 1)
        entriesToShow.forEach { offset ->
            val idx = activeIdx + offset
            val line = lines.getOrNull(idx) ?: return@forEach
            val isCurrent = offset == 0
            val font = StudioFont.resolveForText("hind_siliguri", line.text)
            textPaint.reset()
            textPaint.isAntiAlias = true
            textPaint.typeface = font.loadAndroidTypeface(context, bold = isCurrent)
            textPaint.textSize = minDim * (if (isCurrent) 0.048f else 0.034f)
            textPaint.color = if (isCurrent) {
                0xFFF5F4FA.toInt()
            } else {
                Color.argb(120, 210, 212, 228)
            }
            if (isCurrent) {
                textPaint.setShadowLayer(12f, 0f, 3f, withAlpha(config.spectrumColorArgb.toInt(), 210))
            }
            val layout = StaticLayout.Builder
                .obtain(line.text, 0, line.text.length, textPaint, maxTextW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setIncludePad(false)
                .build()

            canvas.save()
            val y = centerY + offset * (minDim * 0.082f) - layout.height / 2f
            canvas.translate((w - maxTextW) / 2f, y)
            layout.draw(canvas)
            canvas.restore()
        }
    }

    private fun drawTextLayer(
        canvas: Canvas,
        w: Float,
        h: Float,
        timeMs: Long,
        layer: TextLayer
    ) {
        if (layer.text.isBlank()) return
        if (timeMs < layer.startTimeMs || timeMs > layer.endTimeMs) return

        val elapsed = (timeMs - layer.startTimeMs - layer.delayMs).coerceAtLeast(0L)
        val animDur = (layer.animationDurationMs / layer.animationSpeed.coerceIn(0.25f, 3f)).toLong().coerceAtLeast(150L)
        val rawProgress = (elapsed.toFloat() / animDur.toFloat()).coerceIn(0f, 1f)
        val easeOut = 1f - (1f - rawProgress) * (1f - rawProgress) * (1f - rawProgress)

        var displayText = layer.text
        var animAlpha = 1f
        var animScale = 1f
        var animTranslateY = 0f
        var clipRevealFraction = 1f

        when (layer.animation) {
            TextAnimationPreset.FADE_IN -> animAlpha = easeOut
            TextAnimationPreset.FADE_OUT -> {
                val timeUntilEnd = (layer.endTimeMs - timeMs).coerceAtLeast(0L)
                animAlpha = if (timeUntilEnd < animDur) (timeUntilEnd.toFloat() / animDur).coerceIn(0f, 1f) else 1f
            }
            TextAnimationPreset.TYPEWRITER -> {
                val charCount = (layer.text.length * rawProgress).toInt().coerceIn(0, layer.text.length)
                displayText = layer.text.take(charCount)
                if (displayText.isEmpty()) return
            }
            TextAnimationPreset.WORD_BY_WORD -> {
                val words = layer.text.split(" ")
                val wordCount = (words.size * rawProgress).toInt().coerceIn(1, words.size)
                displayText = words.take(wordCount).joinToString(" ")
            }
            TextAnimationPreset.SLIDE_UP -> {
                animAlpha = easeOut
                animTranslateY = (1f - easeOut) * (h * 0.06f)
            }
            TextAnimationPreset.SLIDE_DOWN -> {
                animAlpha = easeOut
                animTranslateY = -(1f - easeOut) * (h * 0.06f)
            }
            TextAnimationPreset.ZOOM_IN -> {
                animAlpha = easeOut
                animScale = 0.72f + 0.28f * easeOut
            }
            TextAnimationPreset.ZOOM_OUT -> {
                animAlpha = easeOut
                animScale = 1.28f - 0.28f * easeOut
            }
            TextAnimationPreset.POP_UP -> {
                animAlpha = rawProgress.coerceIn(0f, 1f)
                val overshoot = sin(rawProgress * PI).toFloat() * 0.14f
                animScale = (0.6f + 0.4f * easeOut + overshoot).coerceAtLeast(0.1f)
            }
            TextAnimationPreset.SMOOTH_REVEAL -> {
                animAlpha = easeOut
                clipRevealFraction = easeOut
            }
        }

        val finalAlpha = (layer.opacity * animAlpha).coerceIn(0f, 1f)
        if (finalAlpha <= 0.01f) return

        val minDim = min(w, h)
        val scaledPx = (layer.fontSizeSp / 360f) * minDim
        val resolvedFont = StudioFont.resolveForText(layer.fontKey, displayText)
        val typeface = resolvedFont.loadAndroidTypeface(context, bold = layer.isBold, italic = layer.isItalic)

        textPaint.reset()
        textPaint.isAntiAlias = true
        textPaint.typeface = typeface
        textPaint.textSize = scaledPx.coerceAtLeast(14f)
        textPaint.letterSpacing = layer.letterSpacing
        textPaint.color = withAlpha(layer.colorArgb.toInt(), (finalAlpha * 255).toInt())

        if (layer.hasShadow) {
            textPaint.setShadowLayer(
                scaledPx * 0.22f,
                0f,
                scaledPx * 0.08f,
                Color.argb((finalAlpha * 180).toInt(), 0, 0, 0)
            )
        }

        val maxBoxWidth = (w * 0.86f).toInt().coerceAtLeast(100)
        val layoutAlign = when (layer.alignment) {
            TextAlignOption.LEFT -> Layout.Alignment.ALIGN_NORMAL
            TextAlignOption.CENTER -> Layout.Alignment.ALIGN_CENTER
            TextAlignOption.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
        }

        val layout = StaticLayout.Builder
            .obtain(displayText, 0, displayText.length, textPaint, maxBoxWidth)
            .setAlignment(layoutAlign)
            .setLineSpacing(0f, layer.lineSpacingMultiplier.coerceIn(0.9f, 2.2f))
            .setIncludePad(true)
            .build()

        val boxW = maxBoxWidth.toFloat()
        val boxH = layout.height.toFloat()
        val cx = w * layer.posXFraction
        val cy = h * layer.posYFraction + animTranslateY

        if (layer.useGradient) {
            textPaint.shader = LinearGradient(
                0f, 0f, boxW, boxH,
                withAlpha(layer.colorArgb.toInt(), (finalAlpha * 255).toInt()),
                withAlpha(layer.gradientEndArgb.toInt(), (finalAlpha * 255).toInt()),
                Shader.TileMode.CLAMP
            )
        }

        canvas.save()
        canvas.translate(cx, cy)
        if (layer.rotationDegrees != 0f) canvas.rotate(layer.rotationDegrees)
        if (animScale != 1f) canvas.scale(animScale, animScale)
        canvas.translate(-boxW / 2f, -boxH / 2f)

        if (clipRevealFraction < 0.999f) {
            canvas.clipRect(0f, 0f, boxW * clipRevealFraction, boxH)
        }

        // Optional pill background behind text
        val bgAlpha = Color.alpha(layer.backgroundArgb.toInt())
        if (bgAlpha > 0) {
            val padX = minDim * 0.035f
            val padY = minDim * 0.02f
            pillPaint.color = withAlpha(layer.backgroundArgb.toInt(), (bgAlpha * finalAlpha).toInt())
            tempRect.set(-padX, -padY, boxW + padX, boxH + padY)
            canvas.drawRoundRect(tempRect, minDim * 0.03f, minDim * 0.03f, pillPaint)
        }

        // Optional crisp outline pass
        if (layer.hasOutline) {
            outlinePaint.set(textPaint)
            outlinePaint.shader = null
            outlinePaint.clearShadowLayer()
            outlinePaint.style = Paint.Style.STROKE
            outlinePaint.strokeWidth = (scaledPx * 0.11f).coerceAtLeast(2f)
            outlinePaint.color = withAlpha(layer.outlineColorArgb.toInt(), (finalAlpha * 255).toInt())
            val outlineLayout = StaticLayout.Builder
                .obtain(displayText, 0, displayText.length, outlinePaint, maxBoxWidth)
                .setAlignment(layoutAlign)
                .setLineSpacing(0f, layer.lineSpacingMultiplier.coerceIn(0.9f, 2.2f))
                .setIncludePad(true)
                .build()
            outlineLayout.draw(canvas)
        }

        layout.draw(canvas)
        textPaint.shader = null
        canvas.restore()
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
    }
}
