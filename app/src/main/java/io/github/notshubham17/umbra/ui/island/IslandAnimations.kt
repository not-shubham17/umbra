package io.github.notshubham17.umbra.ui.island

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.notshubham17.umbra.core.BatteryMode
import io.github.notshubham17.umbra.core.IslandConfig
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * BatteryMode-aware animation specs inspired by Apple's Dynamic Island springs.
 * Never forces 120Hz or runs idle infinite loops.
 */
object IslandAnimations {

    fun sizeSpec(config: IslandConfig, isLowMemory: Boolean): FiniteAnimationSpec<IntSize> {
        if (config.batteryMode == BatteryMode.MAXIMUM_EFFICIENCY || isLowMemory) {
            return tween(durationMillis = 150, easing = FastOutSlowInEasing)
        }
        val speed = config.animationSpeed.coerceIn(0.6f, 1.8f)
        val damping = if (config.batteryMode == BatteryMode.PREMIUM_ANIMATION) {
            (0.68f / config.animationIntensity.coerceIn(0.6f, 1.3f)).coerceIn(0.55f, 0.90f)
        } else {
            0.78f
        }
        return SpringSpec(
            dampingRatio = damping,
            stiffness = Spring.StiffnessMediumLow * speed
        )
    }

    fun fadeSpec(config: IslandConfig, isLowMemory: Boolean): FiniteAnimationSpec<Float> {
        if (config.batteryMode == BatteryMode.MAXIMUM_EFFICIENCY || isLowMemory) {
            return tween(durationMillis = 110)
        }
        val speed = config.animationSpeed.coerceIn(0.6f, 1.8f)
        return tween(durationMillis = (180 / speed).toInt().coerceIn(90, 260), easing = FastOutSlowInEasing)
    }
}

/**
 * Subtle iPhone-style playback waveform.
 * - Zero microphone / audio recording access.
 * - Completely static when paused, in MAXIMUM_EFFICIENCY / BALANCED mode, or under low memory.
 * - Animates smoothly at low cadence (~16 fps) ONLY when [animate] is true (playing + PREMIUM_ANIMATION + screen ON).
 */
@Composable
fun MusicWaveform(
    isPlaying: Boolean,
    animate: Boolean,
    color: Color = Color.White,
    barCount: Int = 5,
    modifier: Modifier = Modifier
) {
    var phaseMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isPlaying, animate) {
        if (isPlaying && animate) {
            while (true) {
                delay(62L)
                phaseMs += 62L
            }
        }
    }

    val staticProfile = remember { floatArrayOf(0.42f, 0.88f, 0.62f, 0.96f, 0.48f) }

    Canvas(modifier = modifier.size(width = (barCount * 4).dp, height = 14.dp)) {
        val spacing = size.width / (barCount * 2f - 1f)
        val barW = spacing.coerceAtLeast(2f)
        val minH = size.height * 0.24f
        val maxH = size.height
        val t = phaseMs / 170.0

        repeat(barCount) { idx ->
            val level = when {
                !isPlaying -> 0.24f
                !animate -> staticProfile[idx % staticProfile.size]
                else -> (0.56 + 0.44 * sin(t + idx * (PI * 0.55))).toFloat().coerceIn(0.22f, 1f)
            }
            val h = minH + (maxH - minH) * level
            val x = idx * spacing * 2f
            val y = (maxH - h) / 2f
            drawRoundRect(
                color = color.copy(alpha = if (isPlaying) 0.92f else 0.42f),
                topLeft = Offset(x, y),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}
