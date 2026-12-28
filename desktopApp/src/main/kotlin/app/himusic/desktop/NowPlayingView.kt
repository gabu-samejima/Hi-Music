package app.himusic.desktop

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.himusic.core.data.player.PlaybackState
import coil3.compose.AsyncImage
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val RING_SPIN_MS = 16000
private const val PULSE_MS = 2600
private const val ARTWORK_SIZE_DP = 330
private const val ARTWORK_IMAGE_DP = 248

/**
 * Full-window "Now Playing" screen: circular album art framed by glowing rings,
 * track details, transport controls and a lyrics toggle.
 */
@Composable
fun NowPlayingView(
    state: PlaybackState,
    shuffleEnabled: Boolean,
    repeatEnabled: Boolean,
    isFavorite: Boolean,
    showLyrics: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleLyrics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = state.currentTrack
    val primary = MaterialTheme.colorScheme.primary
    val background = MaterialTheme.colorScheme.background
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.24f),
                        background,
                        background
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "PLAYING NOW",
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center)
                )
                IconButton(
                    onClick = onToggleFavorite,
                    enabled = track != null,
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                        tint = if (isFavorite) primary else onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            RotatingArtwork(state = state)

            Spacer(Modifier.height(8.dp))

            Text(
                text = track?.title ?: "Nothing playing",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 560.dp)
            )
            val subtitle = track?.artist?.takeIf { it.isNotBlank() } ?: track?.album
            if (subtitle != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 560.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            if (state.durationMs > 0L) {
                Row(
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = formatMs(state.positionMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = onSurfaceVariant
                    )
                    Slider(
                        value = state.positionMs.toFloat().coerceIn(0f, state.durationMs.toFloat()),
                        onValueChange = { onSeek(it.toLong()) },
                        valueRange = 0f..state.durationMs.toFloat(),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatMs(state.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = onSurfaceVariant
                    )
                }
            } else {
                Spacer(Modifier.height(48.dp))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                IconButton(onClick = onToggleShuffle, enabled = track != null) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = if (shuffleEnabled) "Shuffle on" else "Shuffle off",
                        tint = if (shuffleEnabled) primary else onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onPrevious,
                    enabled = track != null,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        modifier = Modifier.size(34.dp)
                    )
                }
                FilledIconButton(
                    onClick = onTogglePlayPause,
                    enabled = track != null,
                    modifier = Modifier.size(76.dp)
                ) {
                    if (state.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 3.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onNext,
                    enabled = track != null,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        modifier = Modifier.size(34.dp)
                    )
                }
                IconButton(onClick = onToggleRepeat, enabled = track != null) {
                    Icon(
                        imageVector = if (repeatEnabled) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = if (repeatEnabled) "Repeat on" else "Repeat off",
                        tint = if (repeatEnabled) primary else onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            TextButton(onClick = onToggleLyrics) {
                Icon(
                    imageVector = Icons.Rounded.Lyrics,
                    contentDescription = null,
                    tint = if (showLyrics) primary else onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "  LYRICS",
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (showLyrics) primary else onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RotatingArtwork(state: PlaybackState) {
    val transition = rememberInfiniteTransition(label = "nowPlayingArtwork")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = RING_SPIN_MS, easing = LinearEasing)
        ),
        label = "rotation"
    )
    val pulsePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = PULSE_MS, easing = LinearEasing)
        ),
        label = "pulse"
    )
    val energy by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0f,
        animationSpec = tween(durationMillis = 600),
        label = "energy"
    )

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val track = state.currentTrack

    Box(
        modifier = Modifier.size(ARTWORK_SIZE_DP.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = size.minDimension / 2f - 4.dp.toPx()
            val innerRadius = outerRadius * 0.87f
            val beat = 0.5f + 0.5f * sin(pulsePhase)
            val glowAlpha = 0.08f + 0.26f * beat * energy
            val orbit = rotation * energy
            val outerAngle = (orbit - 90f) * PI.toFloat() / 180f
            val innerAngle = (-orbit * 1.4f - 90f) * PI.toFloat() / 180f

            // Soft breathing glow around the ring.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = glowAlpha), Color.Transparent),
                    center = center,
                    radius = outerRadius * 1.08f
                ),
                radius = outerRadius * 1.08f,
                center = center
            )

            // Rotating gradient ring.
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        primary.copy(alpha = 0.9f),
                        secondary.copy(alpha = 0.9f),
                        primary.copy(alpha = 0.35f),
                        Color.Transparent
                    ),
                    center = center
                ),
                radius = outerRadius,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )
            drawArc(
                color = secondary,
                startAngle = orbit,
                sweepAngle = 46f + 10f * beat * energy,
                useCenter = false,
                topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                size = Size(outerRadius * 2f, outerRadius * 2f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Thin inner ring with its own counter-rotating arc.
            drawCircle(
                color = onSurfaceVariant.copy(alpha = 0.28f),
                radius = innerRadius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawArc(
                color = primary.copy(alpha = 0.85f),
                startAngle = -orbit * 1.4f,
                sweepAngle = 70f + 14f * beat * energy,
                useCenter = false,
                topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                size = Size(innerRadius * 2f, innerRadius * 2f),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )

            // Orbiting dots.
            drawCircle(
                color = primary,
                radius = 6.dp.toPx(),
                center = center + Offset(
                    cos(outerAngle) * outerRadius,
                    sin(outerAngle) * outerRadius
                )
            )
            drawCircle(
                color = secondary,
                radius = 4.dp.toPx(),
                center = center + Offset(
                    cos(innerAngle) * innerRadius,
                    sin(innerAngle) * innerRadius
                )
            )

            // Subtle highlight sweep over the ring while playing.
            rotate(degrees = orbit * 2f, pivot = center) {
                drawArc(
                    color = Color.White.copy(alpha = 0.18f * energy),
                    startAngle = 0f,
                    sweepAngle = 26f,
                    useCenter = false,
                    topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                    size = Size(outerRadius * 2f, outerRadius * 2f),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        Box(
            modifier = Modifier
                .size(ARTWORK_IMAGE_DP.dp)
                .clip(CircleShape)
                .background(surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (track?.thumbnailUrl == null) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = onSurfaceVariant,
                    modifier = Modifier.size(72.dp)
                )
            } else {
                AsyncImage(
                    model = track.thumbnailUrl,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
