package com.example.core.model

import org.json.JSONArray
import org.json.JSONObject

object StudioJsonCodec {

    fun encode(config: StudioProjectConfig): String {
        val root = JSONObject().apply {
            put("projectName", config.projectName)
            put("category", config.category.key)
            put("aspectRatio", config.aspectRatio.key)
            put("durationMs", config.durationMs)
            put("songId", config.songId ?: JSONObject.NULL)
            put("songUri", config.songUri ?: JSONObject.NULL)
            put("songTitle", config.songTitle)
            put("songArtist", config.songArtist)
            put("songDurationMs", config.songDurationMs)
            put("audioStartMs", config.audioStartMs)
            put("audioVolume", config.audioVolume.toDouble())
            put("photoUri", config.photoUri ?: JSONObject.NULL)
            put("photoScale", config.photoScale.toDouble())
            put("photoPosX", config.photoPosX.toDouble())
            put("photoPosY", config.photoPosY.toDouble())
            put("photoCornerRadiusFraction", config.photoCornerRadiusFraction.toDouble())
            put("photoBorderWidthDp", config.photoBorderWidthDp.toDouble())
            put("photoBorderColorArgb", config.photoBorderColorArgb)
            put("photoGlowIntensity", config.photoGlowIntensity.toDouble())
            put("imageMotionMode", config.imageMotionMode.key)
            put("bounceIntensity", config.bounceIntensity.toDouble())
            put("bassSensitivity", config.bassSensitivity.toDouble())
            put("animationSpeed", config.animationSpeed.toDouble())
            put("spectrumEnabled", config.spectrumEnabled)
            put("visualizerStyle", config.visualizerStyle.key)
            put("spectrumColorArgb", config.spectrumColorArgb)
            put("spectrumSecondaryColorArgb", config.spectrumSecondaryColorArgb)
            put("spectrumHeight", config.spectrumHeight.toDouble())
            put("spectrumThickness", config.spectrumThickness.toDouble())
            put("spectrumPosY", config.spectrumPosY.toDouble())
            put("backgroundMode", config.backgroundMode.key)
            put("backgroundColorArgb", config.backgroundColorArgb)
            put("backgroundGradientEndArgb", config.backgroundGradientEndArgb)
            put("backgroundImageUri", config.backgroundImageUri ?: JSONObject.NULL)
            put("builtInScene", config.builtInScene.key)
            put("backgroundOverlayAlpha", config.backgroundOverlayAlpha.toDouble())
            put("lyricsEnabled", config.lyricsEnabled)
            put("lyricsLrcText", config.lyricsLrcText)
            put("slideshowTransition", config.slideshowTransition.key)
            put("includeWatermark", config.includeWatermark)
            put("customLogoUri", config.customLogoUri ?: JSONObject.NULL)

            val layersArr = JSONArray()
            config.textLayers.forEach { layer ->
                layersArr.put(JSONObject().apply {
                    put("id", layer.id)
                    put("text", layer.text)
                    put("fontKey", layer.fontKey)
                    put("fontSizeSp", layer.fontSizeSp.toDouble())
                    put("colorArgb", layer.colorArgb)
                    put("useGradient", layer.useGradient)
                    put("gradientEndArgb", layer.gradientEndArgb)
                    put("isBold", layer.isBold)
                    put("isItalic", layer.isItalic)
                    put("alignment", layer.alignment.key)
                    put("letterSpacing", layer.letterSpacing.toDouble())
                    put("lineSpacingMultiplier", layer.lineSpacingMultiplier.toDouble())
                    put("hasShadow", layer.hasShadow)
                    put("hasOutline", layer.hasOutline)
                    put("outlineColorArgb", layer.outlineColorArgb)
                    put("backgroundArgb", layer.backgroundArgb)
                    put("posXFraction", layer.posXFraction.toDouble())
                    put("posYFraction", layer.posYFraction.toDouble())
                    put("rotationDegrees", layer.rotationDegrees.toDouble())
                    put("opacity", layer.opacity.toDouble())
                    put("animation", layer.animation.key)
                    put("animationDurationMs", layer.animationDurationMs)
                    put("startTimeMs", layer.startTimeMs)
                    put("endTimeMs", layer.endTimeMs)
                    put("delayMs", layer.delayMs)
                    put("animationSpeed", layer.animationSpeed.toDouble())
                })
            }
            put("textLayers", layersArr)

            val slidesArr = JSONArray()
            config.slideshowItems.forEach { slide ->
                slidesArr.put(JSONObject().apply {
                    put("id", slide.id)
                    put("imageUri", slide.imageUri)
                    put("durationMs", slide.durationMs)
                })
            }
            put("slideshowItems", slidesArr)
        }
        return root.toString()
    }

    fun decode(json: String, projectId: Long = 0L): StudioProjectConfig {
        val obj = JSONObject(json)
        val layers = mutableListOf<TextLayer>()
        val layersArr = obj.optJSONArray("textLayers")
        if (layersArr != null) {
            for (i in 0 until layersArr.length()) {
                val item = layersArr.getJSONObject(i)
                layers.add(
                    TextLayer(
                        id = item.optString("id", "layer_$i"),
                        text = item.optString("text", ""),
                        fontKey = item.optString("fontKey", "hind_siliguri"),
                        fontSizeSp = item.optDouble("fontSizeSp", 26.0).toFloat(),
                        colorArgb = item.optLong("colorArgb", 0xFFF5F4FA),
                        useGradient = item.optBoolean("useGradient", false),
                        gradientEndArgb = item.optLong("gradientEndArgb", 0xFF8B75FF),
                        isBold = item.optBoolean("isBold", true),
                        isItalic = item.optBoolean("isItalic", false),
                        alignment = TextAlignOption.fromKey(item.optString("alignment", "center")),
                        letterSpacing = item.optDouble("letterSpacing", 0.02).toFloat(),
                        lineSpacingMultiplier = item.optDouble("lineSpacingMultiplier", 1.25).toFloat(),
                        hasShadow = item.optBoolean("hasShadow", true),
                        hasOutline = item.optBoolean("hasOutline", false),
                        outlineColorArgb = item.optLong("outlineColorArgb", 0xFF101116),
                        backgroundArgb = item.optLong("backgroundArgb", 0x00000000),
                        posXFraction = item.optDouble("posXFraction", 0.5).toFloat(),
                        posYFraction = item.optDouble("posYFraction", 0.78).toFloat(),
                        rotationDegrees = item.optDouble("rotationDegrees", 0.0).toFloat(),
                        opacity = item.optDouble("opacity", 1.0).toFloat(),
                        animation = TextAnimationPreset.fromKey(item.optString("animation", "fade_in")),
                        animationDurationMs = item.optLong("animationDurationMs", 1200L),
                        startTimeMs = item.optLong("startTimeMs", 0L),
                        endTimeMs = item.optLong("endTimeMs", 30_000L),
                        delayMs = item.optLong("delayMs", 200L),
                        animationSpeed = item.optDouble("animationSpeed", 1.0).toFloat()
                    )
                )
            }
        }

        val slides = mutableListOf<SlideshowItem>()
        val slidesArr = obj.optJSONArray("slideshowItems")
        if (slidesArr != null) {
            for (i in 0 until slidesArr.length()) {
                val item = slidesArr.getJSONObject(i)
                slides.add(
                    SlideshowItem(
                        id = item.optString("id", "slide_$i"),
                        imageUri = item.optString("imageUri", ""),
                        durationMs = item.optLong("durationMs", 4000L)
                    )
                )
            }
        }

        return StudioProjectConfig(
            projectId = projectId,
            projectName = obj.optString("projectName", "Untitled Project"),
            category = CreativeCategory.fromKey(obj.optString("category", "music_status")),
            aspectRatio = AspectRatioPreset.fromKey(obj.optString("aspectRatio", "9:16")),
            durationMs = obj.optLong("durationMs", 15_000L),
            songId = if (obj.isNull("songId")) null else obj.optLong("songId"),
            songUri = if (obj.isNull("songUri")) null else obj.optString("songUri"),
            songTitle = obj.optString("songTitle", ""),
            songArtist = obj.optString("songArtist", ""),
            songDurationMs = obj.optLong("songDurationMs", 0L),
            audioStartMs = obj.optLong("audioStartMs", 0L),
            audioVolume = obj.optDouble("audioVolume", 1.0).toFloat(),
            photoUri = if (obj.isNull("photoUri")) null else obj.optString("photoUri"),
            photoScale = obj.optDouble("photoScale", 1.0).toFloat(),
            photoPosX = obj.optDouble("photoPosX", 0.5).toFloat(),
            photoPosY = obj.optDouble("photoPosY", 0.42).toFloat(),
            photoCornerRadiusFraction = obj.optDouble("photoCornerRadiusFraction", 0.5).toFloat(),
            photoBorderWidthDp = obj.optDouble("photoBorderWidthDp", 3.0).toFloat(),
            photoBorderColorArgb = obj.optLong("photoBorderColorArgb", 0xFF8B75FF),
            photoGlowIntensity = obj.optDouble("photoGlowIntensity", 0.6).toFloat(),
            imageMotionMode = ImageMotionMode.fromKey(obj.optString("imageMotionMode", "beat_zoom")),
            bounceIntensity = obj.optDouble("bounceIntensity", 0.55).toFloat(),
            bassSensitivity = obj.optDouble("bassSensitivity", 0.7).toFloat(),
            animationSpeed = obj.optDouble("animationSpeed", 1.0).toFloat(),
            spectrumEnabled = obj.optBoolean("spectrumEnabled", true),
            visualizerStyle = VisualizerStyle.fromKey(obj.optString("visualizerStyle", "circular_spectrum")),
            spectrumColorArgb = obj.optLong("spectrumColorArgb", 0xFF8B75FF),
            spectrumSecondaryColorArgb = obj.optLong("spectrumSecondaryColorArgb", 0xFFB7A7FF),
            spectrumHeight = obj.optDouble("spectrumHeight", 0.65).toFloat(),
            spectrumThickness = obj.optDouble("spectrumThickness", 0.55).toFloat(),
            spectrumPosY = obj.optDouble("spectrumPosY", 0.42).toFloat(),
            backgroundMode = BackgroundMode.fromKey(obj.optString("backgroundMode", "gradient")),
            backgroundColorArgb = obj.optLong("backgroundColorArgb", 0xFF101116),
            backgroundGradientEndArgb = obj.optLong("backgroundGradientEndArgb", 0xFF231B3E),
            backgroundImageUri = if (obj.isNull("backgroundImageUri")) null else obj.optString("backgroundImageUri"),
            builtInScene = BuiltInScene.fromKey(obj.optString("builtInScene", "midnight_aurora")),
            backgroundOverlayAlpha = obj.optDouble("backgroundOverlayAlpha", 0.35).toFloat(),
            textLayers = layers,
            lyricsEnabled = obj.optBoolean("lyricsEnabled", false),
            lyricsLrcText = obj.optString("lyricsLrcText", ""),
            slideshowItems = slides,
            slideshowTransition = SlideshowTransition.fromKey(obj.optString("slideshowTransition", "crossfade")),
            includeWatermark = obj.optBoolean("includeWatermark", false),
            customLogoUri = if (obj.isNull("customLogoUri")) null else obj.optString("customLogoUri")
        )
    }
}
