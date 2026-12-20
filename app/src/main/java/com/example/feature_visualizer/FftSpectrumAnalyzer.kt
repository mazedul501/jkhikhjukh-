package com.example.feature_visualizer

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class AudioSpectrumFrame(
    val bars: FloatArray = FloatArray(48),
    val waveform: FloatArray = FloatArray(64),
    val bass: Float = 0f,
    val mid: Float = 0f,
    val high: Float = 0f,
    val energy: Float = 0f,
    val isLiveAudio: Boolean = false
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AudioSpectrumFrame) return false
        return bass == other.bass && mid == other.mid && high == other.high &&
            energy == other.energy && isLiveAudio == other.isLiveAudio &&
            bars.contentEquals(other.bars) && waveform.contentEquals(other.waveform)
    }

    override fun hashCode(): Int {
        var result = bars.contentHashCode()
        result = 31 * result + waveform.contentHashCode()
        result = 31 * result + bass.hashCode()
        result = 31 * result + mid.hashCode()
        result = 31 * result + high.hashCode()
        result = 31 * result + energy.hashCode()
        result = 31 * result + isLiveAudio.hashCode()
        return result
    }
}

/**
 * Authentic Radix-2 Cooley-Tukey FFT analyzer turning PCM audio samples into
 * logarithmically spaced spectrum bars, waveform samples, and Bass/Mid/High energy metrics.
 * Used both for real-time ExoPlayer PCM tapping (zero microphone permission) and
 * frame-accurate offline MediaCodec MP4 video export.
 */
class FftSpectrumAnalyzer(
    private val fftSize: Int = 512,
    private val barCount: Int = 48,
    private val waveCount: Int = 64
) {
    private val window = FloatArray(fftSize) { i ->
        (0.5 * (1.0 - cos(2.0 * PI * i / (fftSize - 1)))).toFloat()
    }
    private val real = FloatArray(fftSize)
    private val imag = FloatArray(fftSize)
    private val smoothedBars = FloatArray(barCount)
    private var smoothedBass = 0f
    private var smoothedMid = 0f
    private var smoothedHigh = 0f
    private var smoothedEnergy = 0f

    fun reset() {
        smoothedBars.fill(0f)
        smoothedBass = 0f
        smoothedMid = 0f
        smoothedHigh = 0f
        smoothedEnergy = 0f
    }

    fun analyzePcmMono(
        monoSamples: FloatArray,
        sampleRateHz: Int = 44100,
        smoothing: Float = 0.55f
    ): AudioSpectrumFrame {
        if (monoSamples.isEmpty()) return AudioSpectrumFrame()

        val count = min(fftSize, monoSamples.size)
        var rmsAccum = 0.0
        for (i in 0 until fftSize) {
            val s = if (i < count) monoSamples[i] else 0f
            rmsAccum += s * s
            real[i] = s * window[i]
            imag[i] = 0f
        }

        // Waveform downsample
        val waveform = FloatArray(waveCount) { idx ->
            val srcIdx = ((idx.toFloat() / waveCount) * count).toInt().coerceIn(0, count - 1)
            monoSamples[srcIdx].coerceIn(-1f, 1f)
        }

        // Perform in-place Radix-2 FFT
        fft(real, imag)

        val halfN = fftSize / 2
        val magnitudes = FloatArray(halfN)
        for (i in 0 until halfN) {
            val mag = hypot(real[i].toDouble(), imag[i].toDouble()).toFloat() / (fftSize * 0.25f)
            // Log compression for natural visual loudness curve
            magnitudes[i] = (ln(1f + mag * 14f) / ln(15f)).coerceIn(0f, 1f)
        }

        // Map bins logarithmically across 40Hz..14kHz into barCount bars
        val binHz = sampleRateHz.toFloat() / fftSize.toFloat()
        val minFreq = 40f
        val maxFreq = min(14_000f, sampleRateHz * 0.45f)
        val bars = FloatArray(barCount)

        for (b in 0 until barCount) {
            val f0 = minFreq * Math.pow((maxFreq / minFreq).toDouble(), b.toDouble() / barCount).toFloat()
            val f1 = minFreq * Math.pow((maxFreq / minFreq).toDouble(), (b + 1).toDouble() / barCount).toFloat()
            val startBin = max(1, (f0 / binHz).toInt()).coerceAtMost(halfN - 1)
            val endBin = max(startBin, (f1 / binHz).toInt()).coerceAtMost(halfN - 1)
            var peak = 0f
            for (k in startBin..endBin) {
                if (magnitudes[k] > peak) peak = magnitudes[k]
            }
            val blended = smoothedBars[b] * smoothing + peak * (1f - smoothing)
            smoothedBars[b] = blended
            bars[b] = blended
        }

        fun bandAverage(lowHz: Float, highHz: Float): Float {
            val lo = max(1, (lowHz / binHz).toInt()).coerceAtMost(halfN - 1)
            val hi = max(lo, (highHz / binHz).toInt()).coerceAtMost(halfN - 1)
            var sum = 0f
            for (k in lo..hi) sum += magnitudes[k]
            return (sum / (hi - lo + 1)).coerceIn(0f, 1f)
        }

        val rawBass = bandAverage(30f, 220f)
        val rawMid = bandAverage(220f, 2200f)
        val rawHigh = bandAverage(2200f, 12000f)
        val rawEnergy = sqrt((rmsAccum / count.coerceAtLeast(1))).toFloat().times(2.6f).coerceIn(0f, 1f)

        val alpha = 1f - smoothing * 0.8f
        smoothedBass += (rawBass - smoothedBass) * alpha
        smoothedMid += (rawMid - smoothedMid) * alpha
        smoothedHigh += (rawHigh - smoothedHigh) * alpha
        smoothedEnergy += (rawEnergy - smoothedEnergy) * alpha

        return AudioSpectrumFrame(
            bars = bars,
            waveform = waveform,
            bass = smoothedBass.coerceIn(0f, 1f),
            mid = smoothedMid.coerceIn(0f, 1f),
            high = smoothedHigh.coerceIn(0f, 1f),
            energy = smoothedEnergy.coerceIn(0f, 1f),
            isLiveAudio = true
        )
    }

    private fun fft(re: FloatArray, im: FloatArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }
        var len = 2
        while (len <= n) {
            val angle = -2.0 * PI / len
            val wLenRe = cos(angle).toFloat()
            val wLenIm = sin(angle).toFloat()
            var i = 0
            while (i < n) {
                var wRe = 1f
                var wIm = 0f
                val half = len shr 1
                for (k in 0 until half) {
                    val uRe = re[i + k]
                    val uIm = im[i + k]
                    val vRe = re[i + k + half] * wRe - im[i + k + half] * wIm
                    val vIm = re[i + k + half] * wIm + im[i + k + half] * wRe
                    re[i + k] = uRe + vRe
                    im[i + k] = uIm + vIm
                    re[i + k + half] = uRe - vRe
                    im[i + k + half] = uIm - vIm
                    val nextRe = wRe * wLenRe - wIm * wLenIm
                    wIm = wRe * wLenIm + wIm * wLenRe
                    wRe = nextRe
                }
                i += len
            }
            len = len shl 1
        }
    }
}

/**
 * Shared real-time spectrum bus updated ONLY when active visualizer/studio screens are listening,
 * preserving battery and CPU when the user is simply browsing or listening with screen off.
 */
object LiveAudioSpectrumBus {
    private val _spectrum = MutableStateFlow(AudioSpectrumFrame())
    val spectrum: StateFlow<AudioSpectrumFrame> = _spectrum.asStateFlow()

    @Volatile
    var isAnalysisRequested: Boolean = false

    @Volatile
    var stereoBalance: Float = 0f // -1f (Left) .. 0f (Center) .. +1f (Right)

    fun publish(frame: AudioSpectrumFrame) {
        _spectrum.value = frame
    }

    fun clear() {
        _spectrum.value = AudioSpectrumFrame()
    }
}
