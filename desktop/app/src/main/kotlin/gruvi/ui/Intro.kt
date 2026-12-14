package gruvi.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import gruvi.ui.kit.Ease
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Mark

private const val END = 1700f
private const val INKED = 900f
private const val STEP = 34f
private const val CALM = 3
private const val WAIT = 1500f
private val Pen = CubicBezierEasing(0.45f, 0f, 0.25f, 1f)
private val Fly = CubicBezierEasing(0.6f, 0f, 0.15f, 1f)
private val strokes = listOf(0f to 450f, 380f to 540f, 500f to 620f, 560f to 720f, 660f to 900f)
private val nib = Stroke(34f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val bounds = Rect(-40f, -40f, Mark.size.width + 40f, Mark.size.height + 40f)
private val plain = Paint()
private val mask = Paint().apply { blendMode = BlendMode.DstIn }

@Composable
fun Intro(
    on: Boolean,
    spot: () -> Rect,
    done: () -> Unit,
    content: @Composable () -> Unit,
) {
    val t = remember { mutableFloatStateOf(if (on) 0f else END) }
    Box(Modifier.fillMaxSize().background(Kit.c.bg)) {
        Box(Modifier.fillMaxSize().then(if (on) Modifier.graphicsLayer { translationY = veil(t.floatValue) * 8.dp.toPx() } else Modifier)) {
            content()
        }
        if (on) Overlay(t, spot, done)
    }
}

@Composable
private fun Overlay(
    t: MutableFloatState,
    spot: () -> Rect,
    done: () -> Unit,
) {
    val ink = Kit.c.text
    val bg = Kit.c.bg
    val pens = remember { Mark.pens.map { p -> PathMeasure().apply { setPath(p, false) } } }
    val cut = remember { Path() }
    LaunchedEffect(Unit) {
        tick(t)
        done()
    }
    DisposableEffect(Unit) {
        onDispose {
            t.floatValue = END
            done()
        }
    }
    Canvas(
        Modifier.fillMaxSize().pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                done()
            }
        },
    ) {
        val now = t.floatValue
        drawRect(bg, alpha = veil(now))
        val fly = Fly.transform(span(now, 1200f, 1600f))
        val home = spot()
        val from = 200.dp.toPx() / Mark.size.width
        val to = if (home.isEmpty) from else home.width * 0.62f / Mark.size.width
        val at = lerp(center, if (home.isEmpty) center else home.center, fly)
        val s = lerp(from, to, fly)
        val alpha = 1f - span(now, 1500f, 1650f)
        withTransform({
            translate(at.x - Mark.size.width / 2 * s, at.y - Mark.size.height / 2 * s)
            scale(s, s, Offset.Zero)
        }) {
            letter(now, ink, alpha, pens, cut)
            star(now, ink, alpha)
            dot(now, ink, alpha)
        }
    }
}

private suspend fun tick(t: MutableFloatState) {
    var last = withFrameNanos { it }
    var calm = 0
    var wait = 0f
    while (t.floatValue < END) {
        withFrameNanos { now ->
            val dt = (now - last) / 1_000_000f
            last = now
            calm = if (dt < STEP) calm + 1 else 0
            wait += dt.coerceAtMost(WAIT / 3)
            if (calm >= CALM || wait > WAIT || t.floatValue > 0f) t.floatValue = (t.floatValue + dt.coerceAtMost(STEP)).coerceAtMost(END)
        }
    }
}

private fun span(
    t: Float,
    a: Float,
    b: Float,
): Float = ((t - a) / (b - a)).coerceIn(0f, 1f)

private fun veil(t: Float): Float = 1f - Ease.transform(span(t, 1300f, 1700f))

private fun pop(
    t: Float,
    a: Float,
    mid: Float,
    b: Float,
    from: Float,
    peak: Float,
    rest: Float,
): Float = if (t < mid) lerp(from, peak, Ease.transform(span(t, a, mid))) else lerp(peak, rest, span(t, mid, b))

private fun DrawScope.letter(
    t: Float,
    color: Color,
    alpha: Float,
    pens: List<PathMeasure>,
    cut: Path,
) {
    if (t >= INKED) {
        drawPath(Mark.g, color, alpha)
        return
    }
    drawIntoCanvas { c ->
        c.saveLayer(bounds, plain)
        drawPath(Mark.g, color, alpha)
        c.saveLayer(bounds, mask)
        pens.forEachIndexed { i, m ->
            val (a, b) = strokes[i]
            val k = Pen.transform(span(t, a, b))
            if (k > 0f) {
                cut.reset()
                m.getSegment(0f, m.length * k, cut, true)
                drawPath(cut, Color.White, style = nib)
            }
        }
        c.restore()
        c.restore()
    }
}

private fun DrawScope.star(
    t: Float,
    color: Color,
    alpha: Float,
) {
    if (t < 850f) return
    val s = pop(t, 850f, 1000f, 1100f, 0f, 1.18f, 1f)
    val turn = pop(t, 850f, 1000f, 1100f, -90f, 8f, 0f)
    val fade = pop(t, 850f, 1000f, 1100f, 0f, 1f, 1f)
    withTransform({
        rotate(turn, Mark.hub)
        scale(s, s, Mark.hub)
    }) {
        drawPath(Mark.star, color, alpha * fade)
    }
}

private fun DrawScope.dot(
    t: Float,
    color: Color,
    alpha: Float,
) {
    if (t < 950f) return
    val dy = pop(t, 950f, 1080f, 1150f, -10f, 2f, 0f)
    val s = pop(t, 950f, 1080f, 1150f, 0.4f, 1.1f, 1f)
    val fade = pop(t, 950f, 1080f, 1150f, 0f, 1f, 1f)
    withTransform({
        translate(0f, dy)
        scale(s, s, Mark.drop)
    }) {
        drawPath(Mark.dot, color, alpha * fade)
    }
}
