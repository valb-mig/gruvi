package gruvi.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import gruvi.ui.LocalGraph
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin

private const val STEPS = 40
private const val TICK = 50L
private const val INK = 0.24f
private const val BACK = 0.45f

@Stable
class Pulse {
    var rms by mutableFloatStateOf(0f)
    var peak by mutableFloatStateOf(0f)
    var t by mutableFloatStateOf(0f)
}

private fun Double?.norm(floor: Double): Float = this?.let { ((it + floor) / floor).toFloat().coerceIn(0f, 1f) } ?: 0f

@Composable
fun pulse(on: Boolean): Pulse {
    val deck = LocalGraph.current.deck
    val p = remember { Pulse() }
    LaunchedEffect(on) {
        if (!on) return@LaunchedEffect
        val start = System.nanoTime() - (p.t * 1e9f).toLong()
        while (isActive) {
            val (r, k) = withContext(Dispatchers.IO) { deck.rms() to deck.peak() }
            p.rms = p.rms * 0.45f + r.norm(36.0) * 0.55f
            p.peak = p.peak * 0.45f + k.norm(24.0) * 0.55f
            p.t = (System.nanoTime() - start) / 1e9f
            delay(TICK)
        }
    }
    return p
}

fun Modifier.wave(
    p: Pulse,
    k: State<Float>,
    ink: Color,
): Modifier =
    drawWithCache {
        val back = Path()
        val front = Path()
        val dx = 22.dp.toPx()
        val w = size.width + dx * 2
        val h = size.height + 20.dp.toPx()
        val mid = size.height / 2
        val stops = arrayOf(0f to Color.Transparent, 0.2f to ink, 0.8f to ink, 1f to Color.Transparent)
        val fade = Brush.horizontalGradient(*stops, startX = -dx, endX = size.width + dx)
        val stroke = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round)

        fun trace(
            path: Path,
            j: Int,
            level: Float,
        ) {
            path.reset()
            val amp = (0.25f + 0.75f * level) * h / 4
            for (s in 0..STEPS) {
                val f = s / STEPS.toFloat()
                val y = mid + sin(f * PI * (2.2 + j) + p.t * (2.4 - 0.9 * j)).toFloat() * amp * sin(f * PI).toFloat()
                val x = -dx + f * w
                if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
        }
        onDrawBehind {
            val a = k.value
            if (a <= 0f) return@onDrawBehind
            trace(back, 0, p.peak)
            trace(front, 1, p.rms)
            drawPath(back, fade, alpha = a * INK * BACK, style = stroke)
            drawPath(front, fade, alpha = a * INK, style = stroke)
        }
    }
