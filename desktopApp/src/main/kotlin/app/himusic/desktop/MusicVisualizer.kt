package app.himusic.desktop

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private const val VISUALIZER_BAR_COUNT = 5
private const val VISUALIZER_PERIOD_MS = 2200

/**
 * Small equalizer-style bars for the player bar.
 * The bars rise and fall while music plays and settle to a calm line when paused.
 */
@Composable
fun MusicVisualizer(
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "visualizer")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = VISUALIZER_PERIOD_MS, easing = LinearEasing)
        ),
        label = "phase"
    )
    val energy by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(durationMillis = 350),
        label = "energy"
    )

    val brush = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.primary
        )
    )

    Canvas(modifier = modifier.size(width = 46.dp, height = 24.dp)) {
        val barWidth = size.width / (VISUALIZER_BAR_COUNT * 1.8f)
        val gap = (size.width - barWidth * VISUALIZER_BAR_COUNT) / (VISUALIZER_BAR_COUNT - 1)
        val minHeight = size.height * 0.12f
        val maxRise = size.height - minHeight

        repeat(VISUALIZER_BAR_COUNT) { index ->
            val wave = abs(sin(phase + index * 1.1f)) * 0.65f +
                abs(sin(phase * 1.6f + index * 0.7f)) * 0.35f
            val weight = 1f - abs(index - (VISUALIZER_BAR_COUNT - 1) / 2f) / VISUALIZER_BAR_COUNT
            val height = minHeight + maxRise * wave * energy * weight
            val left = index * (barWidth + gap)

            drawRoundRect(
                brush = brush,
                topLeft = Offset(left, size.height - height),
                size = Size(barWidth, height),
                cornerRadius = CornerRadius(barWidth / 2f)
            )
        }
    }
}
