package com.example

import com.example.core.model.AspectRatioPreset
import com.example.core.model.ExportDurationPreset
import com.example.core.model.ExportDurationValidator
import com.example.core.model.ExportResolution
import com.example.core.model.StudioProjectConfig
import com.example.core.model.VisualizerStyle
import com.example.core.utils.SonoraFormatUtils
import com.example.feature_lyrics.LrcParser
import com.example.feature_visualizer.FftSpectrumAnalyzer
import com.example.feature_visualizer.SpectrumStyleRenderer
import com.example.feature_visualizer.VisualizerTypographyPresets
import com.example.ui.theme.StudioFont
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class SonoraCoreLogicTest {

    @Test
    fun fftAnalyzer_distinguishesBassFromHighFrequency() {
        val sampleRate = 44100
        val fftSize = 512

        val bassSine = FloatArray(fftSize) { i ->
            sin(2.0 * PI * 100.0 * i / sampleRate).toFloat()
        }
        val highSine = FloatArray(fftSize) { i ->
            sin(2.0 * PI * 6000.0 * i / sampleRate).toFloat()
        }

        val bassAnalyzer = FftSpectrumAnalyzer(fftSize = fftSize)
        val bassFrame = bassAnalyzer.analyzePcmMono(bassSine, sampleRate, smoothing = 0f)

        val highAnalyzer = FftSpectrumAnalyzer(fftSize = fftSize)
        val highFrame = highAnalyzer.analyzePcmMono(highSine, sampleRate, smoothing = 0f)

        assertTrue("100Hz tone should produce strong bass > high", bassFrame.bass > bassFrame.high)
        assertTrue("6kHz tone should produce strong high > bass", highFrame.high > highFrame.bass)
        assertTrue("Audio energy should be non-zero for active sine", bassFrame.energy > 0.2f)
        assertEquals(48, bassFrame.bars.size)
        assertEquals(64, bassFrame.waveform.size)
    }

    @Test
    fun lrcParser_parsesMultiTimestampsAndBengaliText() {
        val raw = """
            [ti:Sonora Test]
            [00:02.50] নীরব রাতের সুরে ভাসে মন
            [00:08.00][00:16.25] Chorus Line Together
            [00:05.00] দ্বিতীয় লাইন
        """.trimIndent()

        val parsed = LrcParser.parse(raw)
        assertEquals(4, parsed.size)
        assertEquals(2500L, parsed[0].timestampMs)
        assertEquals("নীরব রাতের সুরে ভাসে মন", parsed[0].text)
        assertEquals(5000L, parsed[1].timestampMs)
        assertEquals(8000L, parsed[2].timestampMs)
        assertEquals(16250L, parsed[3].timestampMs)

        assertEquals(0, LrcParser.activeLineIndex(parsed, 3000L))
        assertEquals(1, LrcParser.activeLineIndex(parsed, 6000L))
        assertEquals(3, LrcParser.activeLineIndex(parsed, 20000L))
    }

    @Test
    fun aspectRatioDimensions_areDivisibleBy16ForH264() {
        val coreRatios = listOf(
            AspectRatioPreset.VERTICAL_9_16,
            AspectRatioPreset.SQUARE_1_1,
            AspectRatioPreset.LANDSCAPE_16_9
        )
        for (ar in coreRatios) {
            for (res in ExportResolution.entries) {
                val (w, h) = ar.dimensions(res)
                assertEquals("Width must be divisible by 16 for $ar $res", 0, w % 16)
                assertEquals("Height must be divisible by 16 for $ar $res", 0, h % 16)
                assertTrue(w >= 320 && h >= 320)
            }
        }
    }

    @Test
    fun exportDurationValidator_blocksSilentLoopingWhenSongIsShorter() {
        // Song is 22 seconds long, user asks for 30s default
        val shortResult = ExportDurationValidator.validate(
            requestedMs = ExportDurationPreset.SEC_30.durationMs!!,
            songDurationMs = 22_000L,
            audioStartMs = 0L
        )
        assertTrue(shortResult.isSongShorterThanRequested)
        assertEquals(22_000L, shortResult.recommendedMs)
        assertEquals(22_000L, shortResult.availableAudioMs)
        assertNotNull(shortResult.explanation)

        // Song is 210 seconds long, user asks for 60s
        val validResult = ExportDurationValidator.validate(
            requestedMs = ExportDurationPreset.SEC_60.durationMs!!,
            songDurationMs = 210_000L,
            audioStartMs = 15_000L
        )
        assertFalse(validResult.isSongShorterThanRequested)
        assertEquals(60_000L, validResult.recommendedMs)
        assertEquals(195_000L, validResult.availableAudioMs)
    }

    @Test
    fun visualizerTypographyPresets_andPrimaryTextLayerUpdateWorkForBengali() {
        assertTrue("Typography presets should be populated", VisualizerTypographyPresets.size >= 4)
        assertTrue(
            "Should include at least one Bengali-ready preset",
            VisualizerTypographyPresets.any { it.fontKey == StudioFont.HIND_SILIGURI.key || it.fontKey == StudioFont.NOTO_BENGALI.key }
        )

        val base = StudioProjectConfig()
        assertEquals(30_000L, base.durationMs)
        val updated = base.withPrimaryTextLayer(
            base.primaryTextLayer.copy(
                text = "নীরব রাতের সুরে ভালোবাসার গল্প।",
                posXFraction = 0.42f,
                posYFraction = 0.72f,
                fontKey = StudioFont.HIND_SILIGURI.key
            )
        )
        assertEquals("নীরব রাতের সুরে ভালোবাসার গল্প।", updated.primaryTextLayer.text)
        assertEquals(0.42f, updated.primaryTextLayer.posXFraction, 0.001f)
        assertEquals(0.72f, updated.primaryTextLayer.posYFraction, 0.001f)
    }

    @Test
    fun bengaliFontResolver_selectsBengaliCapableFontWhenBengaliScriptPresent() {
        val resolved = StudioFont.resolveForText("outfit", "ভালোবাসা এবং সঙ্গীত")
        assertTrue("Bengali text must resolve to Bengali-ready font", resolved.bengaliReady)

        val englishResolved = StudioFont.resolveForText("playfair", "Pure English Quote")
        assertEquals(StudioFont.PLAYFAIR, englishResolved)
    }

    @Test
    fun formatUtils_formatsDurationAndBytesAccurately() {
        assertEquals("0:00", SonoraFormatUtils.formatDuration(0L))
        assertEquals("3:05", SonoraFormatUtils.formatDuration(185_000L))
        assertEquals("1:01:05", SonoraFormatUtils.formatDuration(3_665_000L))
        assertEquals("1.0 KB", SonoraFormatUtils.formatBytes(1024L))
    }

    @Test
    fun visualizerStyles_provide15UniqueAestheticEffectsAndIdleWave() {
        val styles = VisualizerStyle.entries
        assertEquals("Should provide 15 distinct spectrum styles", 15, styles.size)
        assertEquals("All style keys must be unique", styles.size, styles.map { it.key }.toSet().size)
        assertEquals("All style labels must be unique", styles.size, styles.map { it.label }.toSet().size)
        assertTrue("Should include rich radial styles", styles.count { it.isRadial } >= 6)
        assertTrue("Should include rich linear/scenic/wave styles", styles.count { !it.isRadial } >= 6)

        val idle = SpectrumStyleRenderer.buildIdlePreviewSpectrum(1250L)
        assertFalse("Idle preview motion must not be tagged as live audio", idle.isLiveAudio)
        assertEquals(48, idle.bars.size)
        assertEquals(64, idle.waveform.size)
        assertTrue("Idle bars must stay within 0..1", idle.bars.all { it in 0f..1f })
        assertTrue("Idle preview energy should drive smooth visual preview", idle.energy > 0.1f)
    }
}
