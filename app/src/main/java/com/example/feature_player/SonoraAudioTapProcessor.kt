package com.example.feature_player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.feature_visualizer.FftSpectrumAnalyzer
import com.example.feature_visualizer.LiveAudioSpectrumBus
import java.nio.ByteBuffer
import kotlin.math.abs

/**
 * Custom Media3 AudioProcessor attached inside ExoPlayer's AudioSink:
 * 1) Applies genuine Stereo Balance (-1.0 Left .. +1.0 Right) to stereo 16-bit PCM.
 * 2) Feeds decoded PCM frames into FftSpectrumAnalyzer whenever Visualizer/Studio is active,
 *    producing real music-reactive spectrum data with zero microphone permission.
 */
@OptIn(UnstableApi::class)
class SonoraAudioTapProcessor : BaseAudioProcessor() {

    private val analyzer = FftSpectrumAnalyzer(fftSize = 512, barCount = 48, waveCount = 64)
    private val monoRing = FloatArray(512)
    private var ringPos = 0
    private var lastPublishNs = 0L

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        return if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT) {
            inputAudioFormat
        } else {
            AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return

        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        val sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8000)
        val balance = LiveAudioSpectrumBus.stereoBalance.coerceIn(-1f, 1f)
        val applyBalance = channels == 2 && abs(balance) > 0.01f
        val leftGain = if (balance > 0f) (1f - balance) else 1f
        val rightGain = if (balance < 0f) (1f + balance) else 1f
        val captureSpectrum = LiveAudioSpectrumBus.isAnalysisRequested

        val outputBuffer = replaceOutputBuffer(remaining)

        if (!applyBalance && !captureSpectrum) {
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            return
        }

        val frameBytes = channels * 2
        val totalFrames = remaining / frameBytes
        var pos = inputBuffer.position()

        for (frame in 0 until totalFrames) {
            var monoAccum = 0f
            for (ch in 0 until channels) {
                val lo = inputBuffer.get(pos).toInt() and 0xFF
                val hi = inputBuffer.get(pos + 1).toInt()
                val rawSample = (hi shl 8) or lo
                val adjusted = if (applyBalance) {
                    val gain = if (ch == 0) leftGain else rightGain
                    (rawSample * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                } else {
                    rawSample
                }
                outputBuffer.put((adjusted and 0xFF).toByte())
                outputBuffer.put(((adjusted shr 8) and 0xFF).toByte())
                monoAccum += adjusted / 32768f
                pos += 2
            }
            if (captureSpectrum) {
                monoRing[ringPos] = monoAccum / channels
                ringPos++
                if (ringPos >= monoRing.size) {
                    ringPos = 0
                    val now = System.nanoTime()
                    // Cap UI spectrum updates to ~30 Hz for smooth visuals and low battery impact
                    if (now - lastPublishNs >= 32_000_000L) {
                        lastPublishNs = now
                        val spectrumFrame = analyzer.analyzePcmMono(monoRing, sampleRate)
                        LiveAudioSpectrumBus.publish(spectrumFrame)
                    }
                }
            }
        }

        // Copy any trailing bytes
        inputBuffer.position(pos)
        if (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer)
        }
        outputBuffer.flip()
    }

    override fun onFlush() {
        ringPos = 0
        analyzer.reset()
    }

    override fun onReset() {
        ringPos = 0
        analyzer.reset()
        LiveAudioSpectrumBus.clear()
    }
}
