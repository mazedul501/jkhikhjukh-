package com.example.feature_equalizer

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import com.example.feature_visualizer.LiveAudioSpectrumBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

data class EqPreset(
    val name: String,
    /** 10-band levels in dB (-12f..+12f): 31, 62, 125, 250, 500, 1k, 2k, 4k, 8k, 16k Hz */
    val bandDb: List<Float>
)

data class AudioEffectsState(
    val audioSessionId: Int = 0,
    val isEqualizerEnabled: Boolean = false,
    val isEqualizerSupported: Boolean = false,
    val isBassBoostSupported: Boolean = false,
    val isVirtualizerSupported: Boolean = false,
    val isLoudnessSupported: Boolean = false,
    val hardwareBandCount: Int = 0,
    val bandLabels: List<String> = listOf("31", "62", "125", "250", "500", "1K", "2K", "4K", "8K", "16K"),
    val bandLevelsDb: List<Float> = List(10) { 0f },
    val selectedPresetName: String = "Flat",
    val bassBoostStrength: Int = 0, // 0..1000
    val virtualizerStrength: Int = 0, // 0..1000
    val stereoBalance: Float = 0f, // -1f..+1f
    val volumeNormalizationEnabled: Boolean = false,
    val statusNotice: String? = null
)

class AudioEffectsManager {

    companion object {
        val Presets: List<EqPreset> = listOf(
            EqPreset("Flat", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
            EqPreset("Bass Boost", listOf(6f, 5.5f, 4.5f, 2f, 0f, 0f, 0.5f, 1f, 1.5f, 2f)),
            EqPreset("Vocal", listOf(-2f, -1f, 0f, 2f, 4.5f, 5f, 3.5f, 1.5f, 0f, -1f)),
            EqPreset("Acoustic", listOf(2f, 2.5f, 1.5f, 0.5f, 1f, 2f, 3f, 2.5f, 2f, 1f)),
            EqPreset("Electronic", listOf(5f, 4.5f, 2f, 0f, -1.5f, 1f, 2.5f, 4f, 5f, 4.5f)),
            EqPreset("Lo-Fi Warm", listOf(3.5f, 3f, 2.5f, 1.5f, 0.5f, -0.5f, -2f, -3.5f, -4.5f, -5f)),
            EqPreset("Studio Clarity", listOf(1f, 1.5f, 0.5f, -0.5f, 0f, 1.5f, 2.5f, 3.5f, 3f, 2f)),
            EqPreset("Late Night", listOf(3f, 2f, 1f, 0f, 0.5f, 1f, 0.5f, -1f, -2f, -2.5f))
        )

        private val TargetBandHz = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
    }

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private val _state = MutableStateFlow(AudioEffectsState())
    val state: StateFlow<AudioEffectsState> = _state.asStateFlow()

    @Synchronized
    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == _state.value.audioSessionId) return
        releaseEffects()

        var eqSupported = false
        var hwBands = 0
        var bassSupported = false
        var virtSupported = false
        var loudSupported = false
        val unsupportedParts = mutableListOf<String>()

        runCatching {
            equalizer = Equalizer(0, audioSessionId).also { eq ->
                eqSupported = true
                hwBands = eq.numberOfBands.toInt()
            }
        }.onFailure {
            unsupportedParts.add("Hardware Equalizer")
        }

        runCatching {
            bassBoost = BassBoost(0, audioSessionId).also { bb ->
                bassSupported = bb.strengthSupported
            }
        }.onFailure {
            unsupportedParts.add("Bass Boost")
        }

        runCatching {
            virtualizer = Virtualizer(0, audioSessionId).also { vt ->
                virtSupported = vt.strengthSupported
            }
        }.onFailure {
            unsupportedParts.add("Virtualizer")
        }

        runCatching {
            loudnessEnhancer = LoudnessEnhancer(audioSessionId)
            loudSupported = true
        }.onFailure {
            unsupportedParts.add("Volume Normalization")
        }

        val notice = if (unsupportedParts.isEmpty()) {
            null
        } else {
            "Device audio HAL does not expose: ${unsupportedParts.joinToString(", ")}. Supported effects remain active."
        }

        _state.update {
            it.copy(
                audioSessionId = audioSessionId,
                isEqualizerSupported = eqSupported,
                hardwareBandCount = hwBands,
                isBassBoostSupported = bassSupported,
                isVirtualizerSupported = virtSupported,
                isLoudnessSupported = loudSupported,
                statusNotice = notice
            )
        }
        applyCurrentStateToHardware()
    }

    fun restoreSavedSettings(
        enabled: Boolean,
        presetName: String,
        bandLevelsMbCsv: String,
        bassBoostStrength: Int,
        virtualizerStrength: Int,
        stereoBalance: Float,
        volumeNormalization: Boolean
    ) {
        val parsed = bandLevelsMbCsv.split(",")
            .mapNotNull { it.trim().toFloatOrNull() }
            .let { list ->
                if (list.size == 10) list.map { (it / 100f).coerceIn(-12f, 12f) }
                else List(10) { 0f }
            }
        LiveAudioSpectrumBus.stereoBalance = stereoBalance.coerceIn(-1f, 1f)
        _state.update {
            it.copy(
                isEqualizerEnabled = enabled,
                selectedPresetName = presetName,
                bandLevelsDb = parsed,
                bassBoostStrength = bassBoostStrength.coerceIn(0, 1000),
                virtualizerStrength = virtualizerStrength.coerceIn(0, 1000),
                stereoBalance = stereoBalance.coerceIn(-1f, 1f),
                volumeNormalizationEnabled = volumeNormalization
            )
        }
        applyCurrentStateToHardware()
    }

    fun setEnabled(enabled: Boolean) {
        _state.update { it.copy(isEqualizerEnabled = enabled) }
        applyCurrentStateToHardware()
    }

    fun setBandLevel(bandIndex: Int, levelDb: Float) {
        if (bandIndex !in 0..9) return
        val clamped = levelDb.coerceIn(-12f, 12f)
        _state.update { current ->
            val updated = current.bandLevelsDb.toMutableList()
            updated[bandIndex] = clamped
            current.copy(bandLevelsDb = updated, selectedPresetName = "Custom")
        }
        applyCurrentStateToHardware()
    }

    fun applyPreset(preset: EqPreset) {
        _state.update {
            it.copy(
                isEqualizerEnabled = true,
                selectedPresetName = preset.name,
                bandLevelsDb = preset.bandDb
            )
        }
        applyCurrentStateToHardware()
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        _state.update { it.copy(bassBoostStrength = clamped) }
        applyCurrentStateToHardware()
    }

    fun setVirtualizer(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        _state.update { it.copy(virtualizerStrength = clamped) }
        applyCurrentStateToHardware()
    }

    fun setStereoBalance(balance: Float) {
        val clamped = balance.coerceIn(-1f, 1f)
        LiveAudioSpectrumBus.stereoBalance = clamped
        _state.update { it.copy(stereoBalance = clamped) }
    }

    fun setVolumeNormalization(enabled: Boolean) {
        _state.update { it.copy(volumeNormalizationEnabled = enabled) }
        applyCurrentStateToHardware()
    }

    @Synchronized
    private fun applyCurrentStateToHardware() {
        val s = _state.value
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = s.isEqualizerEnabled
                if (s.isEqualizerEnabled) {
                    val range = eq.bandLevelRange
                    val minMb = range[0].toInt()
                    val maxMb = range[1].toInt()
                    val numBands = eq.numberOfBands.toInt()
                    for (hwBand in 0 until numBands) {
                        val centerHz = eq.getCenterFreq(hwBand.toShort()) / 1000
                        val targetDb = interpolateDbForFrequency(centerHz, s.bandLevelsDb)
                        val levelMb = (targetDb * 100f).roundToInt().coerceIn(minMb, maxMb).toShort()
                        eq.setBandLevel(hwBand.toShort(), levelMb)
                    }
                }
            }
        }
        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = s.isEqualizerEnabled && s.bassBoostStrength > 0
                if (bb.strengthSupported) {
                    bb.setStrength(s.bassBoostStrength.toShort())
                }
            }
        }
        runCatching {
            virtualizer?.let { vt ->
                vt.enabled = s.isEqualizerEnabled && s.virtualizerStrength > 0
                if (vt.strengthSupported) {
                    vt.setStrength(s.virtualizerStrength.toShort())
                }
            }
        }
        runCatching {
            loudnessEnhancer?.let { le ->
                le.enabled = s.volumeNormalizationEnabled
                if (s.volumeNormalizationEnabled) {
                    le.setTargetGain(350) // Gentle +3.5dB loudness normalization lift
                }
            }
        }
    }

    private fun interpolateDbForFrequency(freqHz: Int, tenBandDb: List<Float>): Float {
        if (freqHz <= TargetBandHz.first()) return tenBandDb.first()
        if (freqHz >= TargetBandHz.last()) return tenBandDb.last()
        for (i in 0 until TargetBandHz.lastIndex) {
            val f0 = TargetBandHz[i]
            val f1 = TargetBandHz[i + 1]
            if (freqHz in f0..f1) {
                val t = (freqHz - f0).toFloat() / (f1 - f0).coerceAtLeast(1).toFloat()
                return tenBandDb[i] + (tenBandDb[i + 1] - tenBandDb[i]) * t
            }
        }
        return 0f
    }

    @Synchronized
    fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
    }
}
