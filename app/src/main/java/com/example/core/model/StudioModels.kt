package com.example.core.model

import java.util.UUID

enum class VisualizerStyle(
    val key: String,
    val label: String,
    val category: String,
    val isRadial: Boolean
) {
    CIRCULAR_SPECTRUM("circular_spectrum", "Solar Crown", "Radial", true),
    LOTUS_PETALS("lotus_petals", "Lotus Bloom", "Radial", true),
    ORBITAL_GALAXY("orbital_galaxy", "Starlight Orbit", "Radial", true),
    WAVE_RING("wave_ring", "Cyber Halo", "Radial", true),
    BASS_PULSE("bass_pulse", "Shockwave", "Radial", true),
    PRISM_POLYGON("prism_polygon", "Crystal Prism", "Radial", true),
    VINYL_ARCS("vinyl_arcs", "Arc Reactor", "Radial", true),
    WAVEFORM("waveform", "Aurora Silk", "Wave", false),
    LINEAR_SPECTRUM("linear_spectrum", "Glass Bars", "Bars", false),
    MIRROR_SPECTRUM("mirror_spectrum", "Symmetry", "Bars", false),
    LED_MATRIX("led_matrix", "LED Blocks", "Bars", false),
    DNA_HELIX("dna_helix", "Sonic Helix", "Wave", false),
    NEON_SPECTRUM("neon_spectrum", "Neon Peaks", "Scenic", false),
    STARDUST_WAVE("stardust_wave", "Stardust", "Particles", false),
    MINIMAL_SPECTRUM("minimal_spectrum", "Silk Dots", "Minimal", false);

    companion object {
        fun fromKey(key: String): VisualizerStyle = entries.firstOrNull { it.key == key } ?: CIRCULAR_SPECTRUM
    }
}

enum class ImageMotionMode(val key: String, val label: String) {
    BEAT_ZOOM("beat_zoom", "Beat Zoom"),
    BASS_PULSE("bass_pulse", "Bass Pulse"),
    SMOOTH_BOUNCE("smooth_bounce", "Smooth Bounce"),
    SUBTLE_ROTATION("subtle_rotation", "Subtle Spin"),
    SCALE_PULSE("scale_pulse", "Scale Pulse"),
    GLOW_PULSE("glow_pulse", "Glow Pulse"),
    SUBTLE_SHAKE("subtle_shake", "Beat Shake"),
    STATIC("static", "Static");

    companion object {
        fun fromKey(key: String): ImageMotionMode = entries.firstOrNull { it.key == key } ?: BEAT_ZOOM
    }
}

enum class BackgroundMode(val key: String, val label: String) {
    SOLID("solid", "Solid"),
    GRADIENT("gradient", "Gradient"),
    CINEMATIC_DARK("cinematic", "Cinematic"),
    BLURRED_PHOTO("blurred_photo", "Blurred Photo"),
    CUSTOM_IMAGE("custom_image", "Custom Image"),
    DYNAMIC_ARTWORK("dynamic_artwork", "Artwork Glow"),
    BUILT_IN_SCENE("built_in_scene", "Built-in Art");

    companion object {
        fun fromKey(key: String): BackgroundMode = entries.firstOrNull { it.key == key } ?: GRADIENT
    }
}

enum class BuiltInScene(
    val key: String,
    val label: String,
    val topColorArgb: Long,
    val midColorArgb: Long,
    val bottomColorArgb: Long,
    val accentGlowArgb: Long
) {
    MIDNIGHT_AURORA("midnight_aurora", "Midnight Aurora", 0xFF0B0E1D, 0xFF1A1638, 0xFF0C1018, 0xFF8B75FF),
    RAIN_NOIR("rain_noir", "Rain Noir", 0xFF0E141B, 0xFF1A2633, 0xFF0B0F14, 0xFF56CCF2),
    VELVET_DUSK("velvet_dusk", "Velvet Dusk", 0xFF1E0D1B, 0xFF3A162D, 0xFF120A12, 0xFFFF5C8A),
    GOLDEN_HORIZON("golden_horizon", "Golden Dusk", 0xFF1A130C, 0xFF3B2814, 0xFF100C08, 0xFFFFB74D),
    EMERALD_MIST("emerald_mist", "Emerald Mist", 0xFF091A16, 0xFF13332B, 0xFF08100E, 0xFF2ED997),
    MONOCHROME_FILM("monochrome_film", "Monochrome", 0xFF121215, 0xFF23242A, 0xFF0A0A0D, 0xFFD4D6E2);

    companion object {
        fun fromKey(key: String): BuiltInScene = entries.firstOrNull { it.key == key } ?: MIDNIGHT_AURORA
    }
}

enum class TextAnimationPreset(val key: String, val label: String) {
    FADE_IN("fade_in", "Fade In"),
    FADE_OUT("fade_out", "Fade Out"),
    TYPEWRITER("typewriter", "Typewriter"),
    SLIDE_UP("slide_up", "Slide Up"),
    SLIDE_DOWN("slide_down", "Slide Down"),
    ZOOM_IN("zoom_in", "Zoom In"),
    ZOOM_OUT("zoom_out", "Zoom Out"),
    POP_UP("pop_up", "Pop Up"),
    SMOOTH_REVEAL("smooth_reveal", "Smooth Reveal"),
    WORD_BY_WORD("word_by_word", "Word by Word");

    companion object {
        fun fromKey(key: String): TextAnimationPreset = entries.firstOrNull { it.key == key } ?: FADE_IN
    }
}

enum class TextAlignOption(val key: String, val label: String) {
    LEFT("left", "Left"),
    CENTER("center", "Center"),
    RIGHT("right", "Right");

    companion object {
        fun fromKey(key: String): TextAlignOption = entries.firstOrNull { it.key == key } ?: CENTER
    }
}

enum class AspectRatioPreset(
    val key: String,
    val label: String,
    val subtitle: String,
    val widthRatio: Int,
    val heightRatio: Int
) {
    VERTICAL_9_16("9:16", "9:16", "Reels / Shorts / Status", 9, 16),
    SQUARE_1_1("1:1", "1:1", "Square Feed Post", 1, 1),
    LANDSCAPE_16_9("16:9", "16:9", "YouTube / Widescreen", 16, 9),
    PORTRAIT_4_5("4:5", "4:5", "Portrait Social Post", 4, 5);

    val ratioFloat: Float get() = widthRatio.toFloat() / heightRatio.toFloat()

    fun dimensions(resolution: ExportResolution): Pair<Int, Int> {
        val shortEdge = resolution.shortEdge
        val rawW: Int
        val rawH: Int
        if (widthRatio <= heightRatio) {
            rawW = shortEdge
            rawH = (shortEdge * heightRatio) / widthRatio
        } else {
            rawH = shortEdge
            rawW = (shortEdge * widthRatio) / heightRatio
        }
        // MediaCodec H.264 requires dimensions divisible by 16 for universal hardware encoder support
        return ((rawW / 16) * 16).coerceAtLeast(320) to ((rawH / 16) * 16).coerceAtLeast(320)
    }

    companion object {
        fun fromKey(key: String): AspectRatioPreset = entries.firstOrNull { it.key == key } ?: VERTICAL_9_16
    }
}

enum class ExportResolution(val key: String, val label: String, val shortEdge: Int) {
    HD_720P("720p", "720p HD", 720),
    FHD_1080P("1080p", "1080p Full HD", 1080);

    companion object {
        fun fromKey(key: String): ExportResolution = entries.firstOrNull { it.key == key } ?: HD_720P
    }
}

enum class ExportQuality(val key: String, val label: String, val bitrateMultiplier: Float) {
    STANDARD("standard", "Standard", 1.0f),
    HIGH("high", "High Quality", 1.75f);

    companion object {
        fun fromKey(key: String): ExportQuality = entries.firstOrNull { it.key == key } ?: HIGH
    }
}

enum class SlideshowTransition(val key: String, val label: String) {
    CROSSFADE("crossfade", "Crossfade"),
    SLIDE_LEFT("slide_left", "Slide"),
    ZOOM_BLEND("zoom_blend", "Zoom Blend"),
    NONE("none", "Cut");

    companion object {
        fun fromKey(key: String): SlideshowTransition = entries.firstOrNull { it.key == key } ?: CROSSFADE
    }
}

enum class CreativeCategory(val key: String, val label: String) {
    SAD_QUOTES("sad_quotes", "Sad Quotes"),
    LOVE_QUOTES("love_quotes", "Love Quotes"),
    ROMANTIC_STATUS("romantic_status", "Romantic Status"),
    ATTITUDE_STATUS("attitude_status", "Attitude Status"),
    MOTIVATIONAL("motivational", "Motivational"),
    FRIENDSHIP("friendship", "Friendship"),
    ISLAMIC_QUOTES("islamic_quotes", "Islamic Quotes"),
    LIFE_QUOTES("life_quotes", "Life Quotes"),
    PERSONAL_THOUGHTS("personal_thoughts", "Personal Thoughts"),
    LYRICS_VIDEO("lyrics_video", "Lyrics Video"),
    MUSIC_STATUS("music_status", "Music Status"),
    CUSTOM_VIDEO("custom_video", "Custom / Slideshow");

    companion object {
        fun fromKey(key: String): CreativeCategory = entries.firstOrNull { it.key == key } ?: SAD_QUOTES
    }
}

data class TextLayer(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "Music. Feel. Create.",
    val fontKey: String = "hind_siliguri",
    val fontSizeSp: Float = 28f,
    val colorArgb: Long = 0xFFF5F4FA,
    val useGradient: Boolean = false,
    val gradientEndArgb: Long = 0xFF8B75FF,
    val isBold: Boolean = true,
    val isItalic: Boolean = false,
    val alignment: TextAlignOption = TextAlignOption.CENTER,
    val letterSpacing: Float = 0.02f,
    val lineSpacingMultiplier: Float = 1.25f,
    val hasShadow: Boolean = true,
    val hasOutline: Boolean = false,
    val outlineColorArgb: Long = 0xFF101116,
    val backgroundArgb: Long = 0x00000000,
    val posXFraction: Float = 0.5f, // 0f..1f normalized
    val posYFraction: Float = 0.78f,
    val rotationDegrees: Float = 0f,
    val opacity: Float = 1f,
    val animation: TextAnimationPreset = TextAnimationPreset.FADE_IN,
    val animationDurationMs: Long = 1200L,
    val startTimeMs: Long = 0L,
    val endTimeMs: Long = 30_000L,
    val delayMs: Long = 200L,
    val animationSpeed: Float = 1.0f
)

data class SlideshowItem(
    val id: String = UUID.randomUUID().toString(),
    val imageUri: String,
    val durationMs: Long = 4000L
)

data class StudioProjectConfig(
    val projectId: Long = 0L,
    val projectName: String = "SONORA Visualizer",
    val category: CreativeCategory = CreativeCategory.MUSIC_STATUS,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.VERTICAL_9_16,
    val durationMs: Long = 30_000L,

    // Audio
    val songId: Long? = null,
    val songUri: String? = null,
    val songTitle: String = "",
    val songArtist: String = "",
    val songDurationMs: Long = 0L,
    val audioStartMs: Long = 0L,
    val audioVolume: Float = 1.0f,

    // Foreground Photo (Visualizer)
    val photoUri: String? = null,
    val photoScale: Float = 1.0f,
    val photoPosX: Float = 0.5f,
    val photoPosY: Float = 0.40f,
    val photoCornerRadiusFraction: Float = 0.5f, // 0.5 = circle, 0.12 = rounded rect
    val photoBorderWidthDp: Float = 3f,
    val photoBorderColorArgb: Long = 0xFFFF2442,
    val photoGlowIntensity: Float = 0.65f,
    val imageMotionMode: ImageMotionMode = ImageMotionMode.BEAT_ZOOM,
    val bounceIntensity: Float = 0.55f,
    val bassSensitivity: Float = 0.7f,
    val animationSpeed: Float = 1.0f,

    // Visualizer Spectrum
    val spectrumEnabled: Boolean = true,
    val visualizerStyle: VisualizerStyle = VisualizerStyle.CIRCULAR_SPECTRUM,
    val spectrumColorArgb: Long = 0xFFFF2442,
    val spectrumSecondaryColorArgb: Long = 0xFFFF7A8C,
    val spectrumHeight: Float = 0.65f,
    val spectrumThickness: Float = 0.55f,
    val spectrumPosY: Float = 0.40f,

    // Background
    val backgroundMode: BackgroundMode = BackgroundMode.BLURRED_PHOTO,
    val backgroundColorArgb: Long = 0xFF060608,
    val backgroundGradientEndArgb: Long = 0xFF2A0912,
    val backgroundImageUri: String? = null,
    val builtInScene: BuiltInScene = BuiltInScene.VELVET_DUSK,
    val backgroundOverlayAlpha: Float = 0.35f,

    // Single primary custom text overlay (defaults empty so placeholder shows cleanly)
    val textLayers: List<TextLayer> = listOf(
        TextLayer(
            text = "",
            fontKey = "hind_siliguri",
            fontSizeSp = 23f,
            posXFraction = 0.5f,
            posYFraction = 0.78f,
            endTimeMs = 600_000L
        )
    ),

    // Lyrics Mode (optional)
    val lyricsEnabled: Boolean = false,
    val lyricsLrcText: String = "",

    // Slideshow Mode (optional)
    val slideshowItems: List<SlideshowItem> = emptyList(),
    val slideshowTransition: SlideshowTransition = SlideshowTransition.CROSSFADE,

    // Branding / Export defaults
    val includeWatermark: Boolean = false,
    val customLogoUri: String? = null
) {
    val primaryTextLayer: TextLayer
        get() = textLayers.firstOrNull() ?: TextLayer(text = "", endTimeMs = 600_000L)

    fun withPrimaryTextLayer(updated: TextLayer): StudioProjectConfig {
        val rest = if (textLayers.size > 1) textLayers.drop(1) else emptyList()
        return copy(textLayers = listOf(updated.copy(endTimeMs = maxOf(updated.endTimeMs, durationMs, 600_000L))) + rest)
    }
}

enum class ExportDurationPreset(val key: String, val label: String, val durationMs: Long?) {
    SEC_30("30s", "30s", 30_000L),
    SEC_60("60s", "60s", 60_000L),
    SEC_90("90s", "90s", 90_000L),
    FULL_SONG("full", "Full Song", null),
    CUSTOM("custom", "Custom", null)
}

data class DurationValidationResult(
    val requestedMs: Long,
    val availableAudioMs: Long?,
    val isSongShorterThanRequested: Boolean,
    val recommendedMs: Long,
    val explanation: String?
)

object ExportDurationValidator {
    const val DEFAULT_MIN_EXPORT_MS = 30_000L

    /**
     * Validates requested video duration against the selected song's available length.
     * Never silently loops audio: when a track is shorter than requested, explains the
     * limitation clearly and recommends the exact available song duration instead.
     */
    fun validate(
        requestedMs: Long,
        songDurationMs: Long,
        audioStartMs: Long
    ): DurationValidationResult {
        val safeRequested = requestedMs.coerceAtLeast(1000L)
        if (songDurationMs <= 0L) {
            return DurationValidationResult(
                requestedMs = safeRequested,
                availableAudioMs = null,
                isSongShorterThanRequested = false,
                recommendedMs = safeRequested,
                explanation = null
            )
        }
        val available = (songDurationMs - audioStartMs).coerceAtLeast(1000L)
        return if (available + 500L < safeRequested) {
            val availSec = (available / 1000L).coerceAtLeast(1L)
            val reqSec = safeRequested / 1000L
            DurationValidationResult(
                requestedMs = safeRequested,
                availableAudioMs = available,
                isSongShorterThanRequested = true,
                recommendedMs = available,
                explanation = "The selected song has ${availSec}s remaining from the start offset, which is shorter than ${reqSec}s. SONORA will not silently repeat audio—use the available ${availSec}s length or choose a longer track."
            )
        } else {
            DurationValidationResult(
                requestedMs = safeRequested,
                availableAudioMs = available,
                isSongShorterThanRequested = false,
                recommendedMs = safeRequested,
                explanation = null
            )
        }
    }
}

data class ExportConfig(
    val resolution: ExportResolution = ExportResolution.HD_720P,
    val fps: Int = 30,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.VERTICAL_9_16,
    val quality: ExportQuality = ExportQuality.HIGH,
    val audioVolume: Float = 1.0f,
    val includeWatermark: Boolean = false,
    val durationMs: Long = 30_000L
)
