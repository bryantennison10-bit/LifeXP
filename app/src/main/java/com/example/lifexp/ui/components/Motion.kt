package com.example.lifexp.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.lifexp.ui.theme.xp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Wraps [content] so it springs in (fade + slide up + a little scale) when it first appears.
 * [index] staggers neighbours so a list cascades in instead of popping all at once.
 * The slot keeps its full size from the start, so nothing around it jumps.
 */
@Composable
fun Entrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(index.coerceIn(0, 10) * 55L)
        started = true
    }
    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "entrance"
    )
    Box(
        modifier.graphicsLayer {
            alpha = progress.coerceIn(0f, 1f)
            translationY = (1f - progress) * 40.dp.toPx()
            val s = 0.94f + 0.06f * progress
            scaleX = s
            scaleY = s
        }
    ) {
        content()
    }
}

/**
 * A value that grows from 0 to [target] the first time it is shown (bars, rings) and glides
 * smoothly whenever [target] changes afterwards.
 */
@Composable
fun animateGrow(
    target: Float,
    delayMillis: Int = 0,
    label: String = "grow"
): State<Float> {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    return animateFloatAsState(
        targetValue = if (started) target else 0f,
        animationSpec = tween(durationMillis = 850, delayMillis = delayMillis, easing = FastOutSlowInEasing),
        label = label
    )
}

/** Counts up from 0 to [target] the first time, then glides to any new value (XP, percentages). */
@Composable
fun animateCount(target: Int, label: String = "count"): Int {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val value by animateIntAsState(
        targetValue = if (started) target else 0,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = label
    )
    return value
}

/** App-wide "something great happened" events (e.g. a task was completed). */
object Celebrations {
    private val _events = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val events: SharedFlow<Unit> = _events.asSharedFlow()

    fun fire() {
        _events.tryEmit(Unit)
    }
}

private class Particle(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val spin: Float,
    val colorIndex: Int
)

/** Full-screen confetti burst. Place it once, on top of everything; it ignores touches. */
@Composable
fun ConfettiOverlay(modifier: Modifier = Modifier) {
    val progress = remember { Animatable(1f) }
    var particles by remember { mutableStateOf<List<Particle>>(emptyList()) }
    val palette = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.xp.gold,
        MaterialTheme.xp.success,
        Color(0xFFFF6FB5),
        Color(0xFF4DD8F0)
    )

    LaunchedEffect(Unit) {
        Celebrations.events.collect {
            particles = List(64) {
                Particle(
                    // a fan pointing upwards (screen y grows downwards, so angles are negative)
                    angle = (-PI * (0.12 + Random.nextDouble() * 0.76)).toFloat(),
                    speed = 0.25f + Random.nextFloat() * 0.55f,
                    size = 10f + Random.nextFloat() * 12f,
                    spin = (Random.nextFloat() - 0.5f) * 3f,
                    colorIndex = Random.nextInt(6)
                )
            }
            progress.snapTo(0f)
            progress.animateTo(1f, tween(1600, easing = LinearOutSlowInEasing))
        }
    }

    Canvas(modifier.fillMaxSize()) {
        val t = progress.value
        if (t >= 1f || particles.isEmpty()) return@Canvas
        val origin = Offset(size.width / 2f, size.height * 0.6f)
        val gravity = 620.dp.toPx()
        val fade = (1f - (t - 0.55f) / 0.45f).coerceIn(0f, 1f)
        particles.forEach { p ->
            val distance = p.speed * size.minDimension * t
            val x = origin.x + cos(p.angle) * distance
            val y = origin.y + sin(p.angle) * distance + gravity * t * t
            val color = palette[p.colorIndex % palette.size].copy(alpha = fade)
            rotate(degrees = p.spin * t * 360f, pivot = Offset(x, y)) {
                drawRect(
                    color = color,
                    topLeft = Offset(x - p.size / 2f, y - p.size * 0.3f),
                    size = Size(p.size, p.size * 0.6f)
                )
            }
        }
    }
}
