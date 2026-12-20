package com.example.feature_export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.core.model.ExportConfig
import com.example.core.model.StudioProjectConfig
import com.example.feature_visualizer.AudioSpectrumFrame
import com.example.feature_visualizer.FftSpectrumAnalyzer
import com.example.feature_visualizer.StudioBitmapLoader
import com.example.feature_visualizer.StudioFrameRenderer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import kotlin.coroutines.coroutineContext
import kotlin.math.min

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(
        val progress: Float,
        val stageLabel: String,
        val renderedFrames: Int,
        val totalFrames: Int
    ) : ExportUiState

    data class Completed(
        val localFile: File,
        val shareUri: Uri,
        val galleryUri: Uri?,
        val fileSizeBytes: Long,
        val width: Int,
        val height: Int,
        val fps: Int
    ) : ExportUiState

    data class Failed(val message: String) : ExportUiState
    data object Cancelled : ExportUiState
}

/**
 * Native Android MP4 Video Export Pipeline using MediaExtractor, MediaCodec (H.264 + AAC),
 * and MediaMuxer. Renders every frame incrementally via StudioFrameRenderer and computes
 * frame-accurate FFT spectrum frames directly from the user's selected local audio file.
 */
class VideoExportManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var activeJob: Job? = null

    private val _state = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val state: StateFlow<ExportUiState> = _state.asStateFlow()

    fun startExport(projectConfig: StudioProjectConfig, exportConfig: ExportConfig) {
        activeJob?.cancel()
        activeJob = scope.launch {
            runExportPipeline(projectConfig, exportConfig)
        }
    }

    fun cancelExport() {
        activeJob?.cancel()
        activeJob = null
        _state.value = ExportUiState.Cancelled
    }

    fun resetState() {
        if (_state.value !is ExportUiState.Exporting) {
            _state.value = ExportUiState.Idle
        }
    }

    fun buildShareIntent(shareUri: Uri, title: String): Intent {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, shareUri)
            putExtra(Intent.EXTRA_TITLE, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(intent, "Share SONORA Video")
    }

    fun buildPreviewIntent(shareUri: Uri): Intent {
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(shareUri, "video/mp4")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun saveCompletedToGallery(completed: ExportUiState.Completed) {
        if (completed.galleryUri != null) return
        scope.launch(Dispatchers.IO) {
            val saved = saveMp4ToGallery(completed.localFile, completed.localFile.name)
            if (saved != null) {
                _state.value = completed.copy(galleryUri = saved)
            }
        }
    }

    private suspend fun runExportPipeline(
        baseConfig: StudioProjectConfig,
        exportConfig: ExportConfig
    ) {
        val clampedDurationMs = exportConfig.durationMs.coerceIn(1000L, 600_000L)
        val effectiveConfig = baseConfig.copy(
            aspectRatio = exportConfig.aspectRatio,
            durationMs = clampedDurationMs,
            audioVolume = exportConfig.audioVolume,
            includeWatermark = exportConfig.includeWatermark,
            textLayers = baseConfig.textLayers.map { layer ->
                layer.copy(endTimeMs = maxOf(layer.endTimeMs, clampedDurationMs + 1000L))
            }
        )
        val (width, height) = exportConfig.aspectRatio.dimensions(exportConfig.resolution)
        val fps = exportConfig.fps.coerceIn(24, 60)
        val durationMs = effectiveConfig.durationMs
        val totalFrames = ((durationMs / 1000.0) * fps).toInt().coerceAtLeast(fps)

        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val safeName = effectiveConfig.projectName
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(28)
            .ifBlank { "SONORA_Video" }
        val timestamp = System.currentTimeMillis()
        val outputFile = File(exportsDir, "${safeName}_$timestamp.mp4")
        val tempAudioFile = File(context.cacheDir, "sonora_aac_$timestamp.m4a")

        var assets = StudioBitmapLoader.loadAssets(context, effectiveConfig, maxEdgePx = maxOf(width, height))
        try {
            _state.value = ExportUiState.Exporting(
                progress = 0.02f,
                stageLabel = "Preparing audio & FFT spectrum...",
                renderedFrames = 0,
                totalFrames = totalFrames
            )

            // Stage 1: Decode audio for real frame-accurate FFT spectrum + transcode AAC track
            val audioPrepResult = if (!effectiveConfig.songUri.isNullOrBlank()) {
                prepareAudioAndSpectrum(
                    songUriString = effectiveConfig.songUri,
                    audioStartMs = effectiveConfig.audioStartMs,
                    durationMs = durationMs,
                    volume = effectiveConfig.audioVolume,
                    fps = fps,
                    totalFrames = totalFrames,
                    tempAudioOut = tempAudioFile
                )
            } else null

            coroutineContext.ensureActive()

            // Stage 2: Incremental H.264 Canvas-to-Surface encoding + MP4 muxing
            val spectrumTimeline = audioPrepResult?.spectrumFrames
            val hasPreparedAudio = audioPrepResult?.hasAudioTrack == true && tempAudioFile.exists() && tempAudioFile.length() > 0L

            encodeAndMuxVideo(
                outputFile = outputFile,
                preparedAudioFile = if (hasPreparedAudio) tempAudioFile else null,
                width = width,
                height = height,
                fps = fps,
                totalFrames = totalFrames,
                qualityMultiplier = exportConfig.quality.bitrateMultiplier,
                config = effectiveConfig,
                spectrumTimeline = spectrumTimeline,
                assets = assets
            )

            coroutineContext.ensureActive()

            _state.value = ExportUiState.Exporting(
                progress = 0.96f,
                stageLabel = "Saving to Gallery...",
                renderedFrames = totalFrames,
                totalFrames = totalFrames
            )

            val galleryUri = withContext(Dispatchers.IO) {
                saveMp4ToGallery(outputFile, "${safeName}_$timestamp.mp4")
            }
            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outputFile
            )

            _state.value = ExportUiState.Completed(
                localFile = outputFile,
                shareUri = shareUri,
                galleryUri = galleryUri,
                fileSizeBytes = outputFile.length(),
                width = width,
                height = height,
                fps = fps
            )
        } catch (cancel: CancellationException) {
            if (outputFile.exists()) outputFile.delete()
            _state.value = ExportUiState.Cancelled
            throw cancel
        } catch (err: Throwable) {
            if (outputFile.exists()) outputFile.delete()
            _state.value = ExportUiState.Failed(
                err.message ?: "Video export failed due to device encoder limits."
            )
        } finally {
            if (tempAudioFile.exists()) tempAudioFile.delete()
            assets.recycleAll()
        }
    }

    private data class AudioPrepResult(
        val spectrumFrames: Array<AudioSpectrumFrame>,
        val hasAudioTrack: Boolean
    )

    private suspend fun prepareAudioAndSpectrum(
        songUriString: String,
        audioStartMs: Long,
        durationMs: Long,
        volume: Float,
        fps: Int,
        totalFrames: Int,
        tempAudioOut: File
    ): AudioPrepResult? = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var aacEncoder: MediaCodec? = null
        var audioMuxer: MediaMuxer? = null

        try {
            extractor.setDataSource(context, Uri.parse(songUriString), null)
            var audioTrackIdx = -1
            var inputFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIdx = i
                    inputFormat = fmt
                    break
                }
            }
            if (audioTrackIdx < 0 || inputFormat == null) return@withContext null

            extractor.selectTrack(audioTrackIdx)
            val startUs = audioStartMs * 1000L
            val endUs = (audioStartMs + durationMs) * 1000L
            if (startUs > 0L) {
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            val inputMime = inputFormat.getString(MediaFormat.KEY_MIME) ?: return@withContext null
            val sampleRate = inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val channelCount = inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 2)

            decoder = MediaCodec.createDecoderByType(inputMime).apply {
                configure(inputFormat, null, null, 0)
                start()
            }

            val aacFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channelCount).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 160_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 65_536)
            }
            aacEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                configure(aacFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }
            audioMuxer = MediaMuxer(tempAudioOut.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val spectrumFrames = Array(totalFrames) { AudioSpectrumFrame() }
            val fftAnalyzer = FftSpectrumAnalyzer(fftSize = 512, barCount = 48, waveCount = 64)
            val monoWindow = FloatArray(512)
            var monoFill = 0
            var lastFilledFrame = -1

            val decInfo = MediaCodec.BufferInfo()
            val encInfo = MediaCodec.BufferInfo()
            var muxerTrackIdx = -1
            var muxerStarted = false
            var inputDone = false
            var decodeDone = false
            var totalPcmFramesEncoded = 0L
            val maxPcmFrames = (sampleRate.toLong() * durationMs) / 1000L

            fun drainAacEncoder(endOfStream: Boolean) {
                val enc = aacEncoder ?: return
                if (endOfStream) {
                    val inIdx = enc.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        enc.queueInputBuffer(inIdx, 0, 0, (totalPcmFramesEncoded * 1_000_000L) / sampleRate, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    }
                }
                while (true) {
                    val outIdx = enc.dequeueOutputBuffer(encInfo, if (endOfStream) 10_000 else 0)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                muxerTrackIdx = audioMuxer!!.addTrack(enc.outputFormat)
                                audioMuxer!!.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = enc.getOutputBuffer(outIdx)
                            if (outBuf != null && encInfo.size > 0 && (encInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && muxerStarted) {
                                outBuf.position(encInfo.offset)
                                outBuf.limit(encInfo.offset + encInfo.size)
                                audioMuxer!!.writeSampleData(muxerTrackIdx, outBuf, encInfo)
                            }
                            enc.releaseOutputBuffer(outIdx, false)
                            if ((encInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                        else -> break
                    }
                }
            }

            fun feedPcmToAac(pcmBytes: ByteArray, length: Int) {
                val enc = aacEncoder ?: return
                var offset = 0
                while (offset < length) {
                    val inIdx = enc.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val inBuf = enc.getInputBuffer(inIdx) ?: break
                        inBuf.clear()
                        val chunk = min(inBuf.remaining(), length - offset)
                        inBuf.put(pcmBytes, offset, chunk)
                        val ptsUs = (totalPcmFramesEncoded * 1_000_000L) / sampleRate
                        enc.queueInputBuffer(inIdx, 0, chunk, ptsUs, 0)
                        totalPcmFramesEncoded += chunk / (channelCount * 2)
                        offset += chunk
                    }
                    drainAacEncoder(false)
                }
            }

            while (!decodeDone) {
                coroutineContext.ensureActive()

                if (!inputDone) {
                    val inIdx = decoder.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val inBuf = decoder.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        val sampleTime = extractor.sampleTime
                        if (sampleSize < 0 || sampleTime > endUs) {
                            decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            decoder.queueInputBuffer(inIdx, 0, sampleSize, sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = decoder.dequeueOutputBuffer(decInfo, 10_000)
                if (outIdx >= 0) {
                    val outBuf = decoder.getOutputBuffer(outIdx)
                    val relPtsUs = decInfo.presentationTimeUs - startUs
                    if (outBuf != null && decInfo.size > 0 && relPtsUs >= 0L && totalPcmFramesEncoded < maxPcmFrames) {
                        val bytes = ByteArray(decInfo.size)
                        outBuf.position(decInfo.offset)
                        outBuf.get(bytes)

                        // Scale volume & extract mono samples for FFT timeline
                        val frameBytes = channelCount * 2
                        val pcmFrames = bytes.size / frameBytes
                        val vol = volume.coerceIn(0f, 1.5f)
                        for (f in 0 until pcmFrames) {
                            var monoSum = 0f
                            val base = f * frameBytes
                            for (c in 0 until channelCount) {
                                val lo = bytes[base + c * 2].toInt() and 0xFF
                                val hi = bytes[base + c * 2 + 1].toInt()
                                val raw = (hi shl 8) or lo
                                val scaled = (raw * vol).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                                if (vol != 1f) {
                                    bytes[base + c * 2] = (scaled and 0xFF).toByte()
                                    bytes[base + c * 2 + 1] = ((scaled shr 8) and 0xFF).toByte()
                                }
                                monoSum += scaled / 32768f
                            }
                            monoWindow[monoFill++] = monoSum / channelCount
                            if (monoFill >= monoWindow.size) {
                                monoFill = 0
                                val currentAudioMs = ((totalPcmFramesEncoded + f) * 1000L) / sampleRate
                                val targetFrame = ((currentAudioMs * fps) / 1000L).toInt().coerceIn(0, totalFrames - 1)
                                val analyzed = fftAnalyzer.analyzePcmMono(monoWindow, sampleRate, smoothing = 0.50f)
                                val fillStart = (lastFilledFrame + 1).coerceAtLeast(0)
                                for (k in fillStart..targetFrame) {
                                    spectrumFrames[k] = analyzed
                                }
                                lastFilledFrame = targetFrame
                            }
                        }

                        feedPcmToAac(bytes, bytes.size)

                        val prepFrac = (totalPcmFramesEncoded.toFloat() / maxPcmFrames.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                        _state.value = ExportUiState.Exporting(
                            progress = 0.02f + prepFrac * 0.16f,
                            stageLabel = "Analyzing audio spectrum (${(prepFrac * 100).toInt()}%)...",
                            renderedFrames = 0,
                            totalFrames = totalFrames
                        )
                    }
                    decoder.releaseOutputBuffer(outIdx, false)
                    if ((decInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0 || totalPcmFramesEncoded >= maxPcmFrames) {
                        decodeDone = true
                    }
                }
            }

            // Fill any trailing spectrum frames cleanly
            if (lastFilledFrame in 0 until (totalFrames - 1)) {
                val tail = spectrumFrames[lastFilledFrame]
                for (k in (lastFilledFrame + 1) until totalFrames) {
                    spectrumFrames[k] = tail
                }
            }

            drainAacEncoder(true)
            AudioPrepResult(spectrumFrames = spectrumFrames, hasAudioTrack = muxerStarted)
        } finally {
            runCatching { decoder?.stop(); decoder?.release() }
            runCatching { aacEncoder?.stop(); aacEncoder?.release() }
            runCatching { audioMuxer?.stop(); audioMuxer?.release() }
            runCatching { extractor.release() }
        }
    }

    private suspend fun encodeAndMuxVideo(
        outputFile: File,
        preparedAudioFile: File?,
        width: Int,
        height: Int,
        fps: Int,
        totalFrames: Int,
        qualityMultiplier: Float,
        config: StudioProjectConfig,
        spectrumTimeline: Array<AudioSpectrumFrame>?,
        assets: com.example.feature_visualizer.StudioRenderAssets
    ) {
        val renderer = StudioFrameRenderer(context)
        val baseBitrate = ((width.toLong() * height.toLong() * fps.toLong()) / 8L)
            .coerceIn(2_500_000L, 14_000_000L)
        val targetBitrate = (baseBitrate * qualityMultiplier).toInt().coerceIn(2_500_000, 18_000_000)

        val videoFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, targetBitrate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var audioExtractor: MediaExtractor? = null
        var audioFormat: MediaFormat? = null
        var inputSurface: android.view.Surface? = null

        try {
            if (preparedAudioFile != null && preparedAudioFile.exists()) {
                val ex = MediaExtractor()
                ex.setDataSource(preparedAudioFile.absolutePath)
                if (ex.trackCount > 0) {
                    ex.selectTrack(0)
                    audioFormat = ex.getTrackFormat(0)
                    audioExtractor = ex
                } else {
                    ex.release()
                }
            }

            encoder.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = encoder.createInputSurface()
            encoder.start()

            val bufferInfo = MediaCodec.BufferInfo()
            var videoTrackIdx = -1
            var audioTrackIdx = -1
            var muxerStarted = false

            fun drainVideo(endOfStream: Boolean) {
                if (endOfStream) encoder.signalEndOfInputStream()
                while (true) {
                    val outIdx = encoder.dequeueOutputBuffer(bufferInfo, if (endOfStream) 15_000 else 0)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                videoTrackIdx = muxer.addTrack(encoder.outputFormat)
                                if (audioFormat != null) {
                                    audioTrackIdx = muxer.addTrack(audioFormat)
                                }
                                muxer.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            val encoded = encoder.getOutputBuffer(outIdx)
                            if (encoded != null && bufferInfo.size > 0 && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && muxerStarted) {
                                encoded.position(bufferInfo.offset)
                                encoded.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(videoTrackIdx, encoded, bufferInfo)
                            }
                            encoder.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            val emptySpectrum = AudioSpectrumFrame()
            val frameDurationNs = 1_000_000_000L / fps

            for (frameIdx in 0 until totalFrames) {
                coroutineContext.ensureActive()

                val timeMs = (frameIdx * 1000L) / fps
                val spectrum = spectrumTimeline?.getOrNull(frameIdx) ?: emptySpectrum
                val canvas = inputSurface.lockCanvas(null)
                try {
                    renderer.renderFrame(
                        canvas = canvas,
                        width = width,
                        height = height,
                        timeMs = timeMs,
                        config = config,
                        spectrum = spectrum,
                        assets = assets
                    )
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                // Pace software canvas surface timestamps cleanly and drain H.264 packets
                drainVideo(false)

                if (frameIdx % 4 == 0 || frameIdx == totalFrames - 1) {
                    val renderFrac = (frameIdx + 1).toFloat() / totalFrames.toFloat()
                    _state.value = ExportUiState.Exporting(
                        progress = 0.18f + renderFrac * 0.72f,
                        stageLabel = "Encoding H.264 video (${frameIdx + 1}/$totalFrames frames)...",
                        renderedFrames = frameIdx + 1,
                        totalFrames = totalFrames
                    )
                }
                // Brief yield so encoder surface queue advances monotonically
                if (frameDurationNs > 0L && frameIdx % 8 == 0) {
                    kotlinx.coroutines.yield()
                }
            }

            drainVideo(true)

            // Mux synchronized AAC audio packets into final MP4
            if (muxerStarted && audioTrackIdx >= 0 && audioExtractor != null) {
                _state.value = ExportUiState.Exporting(
                    progress = 0.92f,
                    stageLabel = "Muxing synchronized AAC audio...",
                    renderedFrames = totalFrames,
                    totalFrames = totalFrames
                )
                val audioBuf = ByteBuffer.allocate(65_536)
                val audioInfo = MediaCodec.BufferInfo()
                while (true) {
                    coroutineContext.ensureActive()
                    val size = audioExtractor.readSampleData(audioBuf, 0)
                    if (size < 0) break
                    audioInfo.offset = 0
                    audioInfo.size = size
                    audioInfo.presentationTimeUs = audioExtractor.sampleTime.coerceAtLeast(0L)
                    audioInfo.flags = if ((audioExtractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                        MediaCodec.BUFFER_FLAG_KEY_FRAME
                    } else 0
                    muxer.writeSampleData(audioTrackIdx, audioBuf, audioInfo)
                    audioExtractor.advance()
                }
            }
        } finally {
            runCatching { inputSurface?.release() }
            runCatching { encoder.stop(); encoder.release() }
            runCatching { audioExtractor?.release() }
            runCatching { muxer.stop(); muxer.release() }
        }
    }

    private fun saveMp4ToGallery(sourceFile: File, displayName: String): Uri? {
        if (!sourceFile.exists()) return null
        return runCatching {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/SONORA")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val done = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
            }
            uri
        }.getOrNull()
    }
}
