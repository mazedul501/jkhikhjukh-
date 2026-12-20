package com.example.feature_visualizer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.core.model.StudioProjectConfig

/**
 * Real-time WYSIWYG composition preview for the Music Visualizer.
 * Displays selected photo, beat-reactive animation, real FFT audio spectrum,
 * optional blurred background & glow, and custom text overlay.
 * Supports direct drag-to-reposition for the custom text overlay right on the preview.
 */
@Composable
fun VisualizerPreview(
    renderer: StudioFrameRenderer,
    config: StudioProjectConfig,
    spectrum: AudioSpectrumFrame,
    assets: StudioRenderAssets,
    previewTimeMs: Long,
    isPreviewPlaying: Boolean,
    onTogglePreviewPlay: () -> Unit,
    onRepositionText: (posXFraction: Float, posYFraction: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var viewportSize by remember { mutableStateOf(IntSize(1, 1)) }
    val latestConfig by rememberUpdatedState(config)
    val latestOnReposition by rememberUpdatedState(onRepositionText)
    val hasText = config.primaryTextLayer.text.isNotBlank()

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .aspectRatio(config.aspectRatio.ratioFloat, matchHeightConstraintsFirst = true)
                .clip(RoundedCornerShape(18.dp))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(18.dp)
                )
                .onSizeChanged { viewportSize = it }
                .pointerInput(hasText) {
                    if (!hasText) return@pointerInput
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val w = viewportSize.width.coerceAtLeast(1).toFloat()
                        val h = viewportSize.height.coerceAtLeast(1).toFloat()
                        val currentLayer = latestConfig.primaryTextLayer
                        val nextX = (currentLayer.posXFraction + dragAmount.x / w).coerceIn(0.10f, 0.90f)
                        val nextY = (currentLayer.posYFraction + dragAmount.y / h).coerceIn(0.10f, 0.92f)
                        latestOnReposition(nextX, nextY)
                    }
                }
                .testTag("visualizer_live_preview")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width.toInt().coerceAtLeast(1)
                val h = size.height.toInt().coerceAtLeast(1)
                drawIntoCanvas { canvas ->
                    renderer.renderFrame(
                        canvas = canvas.nativeCanvas,
                        width = w,
                        height = h,
                        timeMs = previewTimeMs,
                        config = config,
                        spectrum = spectrum,
                        assets = assets
                    )
                }
            }

            if (hasText) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0x99101116),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenWith,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Drag to move text",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = Color(0xB3101116),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            ) {
                IconButton(
                    onClick = onTogglePreviewPlay,
                    modifier = Modifier.testTag("viz_preview_play_btn")
                ) {
                    Icon(
                        imageVector = if (isPreviewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPreviewPlaying) "Pause preview" else "Play preview",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
