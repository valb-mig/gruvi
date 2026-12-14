package gruvi.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import gruvi.eq.Curve
import gruvi.eq.Outs
import gruvi.eq.Preset
import gruvi.event.Ctx.Out
import gruvi.ui.LocalGraph
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Pill
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.res.R
import gruvi.ui.res.eq
import gruvi.ui.res.eq_bass
import gruvi.ui.res.eq_custom
import gruvi.ui.res.eq_flat
import gruvi.ui.res.eq_note
import gruvi.ui.res.eq_sub
import gruvi.ui.res.eq_treble
import gruvi.ui.res.eq_voice
import gruvi.ui.res.out_bluetooth
import gruvi.ui.res.out_speaker
import gruvi.ui.res.out_wired
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private val round = RoundedCornerShape(Radius.l)

@Composable
internal fun Tuner() {
    val g = LocalGraph.current
    val live by g.out.collectAsState()
    val now = Outs.slot(live ?: Out.Other)
    val outs by g.settings.eq.collectAsState()
    var slot by remember { mutableStateOf(now) }
    LaunchedEffect(now) { slot = now }
    val curve = outs.of(slot)
    Column(
        Modifier.fillMaxWidth().clip(round).background(Kit.c.raised).padding(Space.l),
        verticalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            Column(Modifier.weight(1f)) {
                T(stringResource(R.string.eq), style = Kit.t.strong)
                T(stringResource(R.string.eq_sub), style = Kit.t.sub, color = Kit.c.sub, lines = 2)
            }
            Pill(Outs.slots.map { it to stringResource(label(it)) }, slot, { slot = it }, mark = now)
        }
        Plot(curve) { band, db -> g.settings.eq(slot, curve.set(band, db)) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Pill<Preset?>(
                Preset.entries.map { it to stringResource(label(it)) },
                curve.preset,
                { it?.let { p -> g.settings.eq(slot, p.curve) } },
            )
            Spacer(Modifier.weight(1f))
            T(stringResource(label(slot)) + " · " + stringResource(label(curve.preset)), style = Kit.t.sub, color = Kit.c.sub)
        }
        T(stringResource(R.string.eq_note), Modifier.padding(horizontal = Space.xs), style = Kit.t.sub, color = Kit.c.faint)
    }
}

private fun label(o: Out): StringResource =
    when (o) {
        Out.Wired -> R.string.out_wired
        Out.Bluetooth -> R.string.out_bluetooth
        else -> R.string.out_speaker
    }

private fun label(p: Preset?): StringResource =
    when (p) {
        Preset.Flat -> R.string.eq_flat
        Preset.Bass -> R.string.eq_bass
        Preset.Voice -> R.string.eq_voice
        Preset.Treble -> R.string.eq_treble
        null -> R.string.eq_custom
    }

@Composable
private fun Plot(
    curve: Curve,
    set: (Int, Int) -> Unit,
) {
    val cur by rememberUpdatedState(curve)
    val put by rememberUpdatedState(set)
    val measurer = rememberTextMeasurer()
    val c = Kit.c
    val tag = Kit.t.tiny.copy(color = c.text, fontWeight = FontWeight.SemiBold)
    val hz = Kit.t.tiny.copy(color = c.sub)
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(220.dp)
            .pointerHoverIcon(PointerIcon.Hand)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val band = (down.position.x / size.width * BANDS).toInt().coerceIn(0, BANDS - 1)
                    fun at(y: Float) {
                        val box = Frame(size.width.toFloat(), size.height.toFloat(), MARGIN.toPx())
                        val db = box.db(y)
                        if (db != cur.gains[band]) put(band, db)
                    }
                    down.consume()
                    at(down.position.y)
                    drag(down.id) {
                        it.consume()
                        at(it.position.y)
                    }
                }
            },
    ) {
        val box = Frame(size.width, size.height, MARGIN.toPx())
        val pts = curve.gains.mapIndexed { i, g -> Offset(box.x(i), box.y(g)) }
        drawLine(c.line, Offset(0f, box.top), Offset(size.width, box.top), 1.dp.toPx())
        drawLine(c.line, Offset(0f, box.bottom), Offset(size.width, box.bottom), 1.dp.toPx())
        drawLine(
            c.faint,
            Offset(0f, box.zero),
            Offset(size.width, box.zero),
            1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 4.dp.toPx())),
        )
        drawPath(
            trace(pts, size.width).apply {
                lineTo(size.width, box.zero)
                lineTo(0f, box.zero)
                close()
            },
            Color.White.copy(alpha = 0.09f),
        )
        drawPath(trace(pts, size.width), c.text, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
        pts.forEachIndexed { i, p ->
            drawCircle(c.raised, 12.dp.toPx(), p)
            drawCircle(c.text, 8.dp.toPx(), p)
            val g = curve.gains[i]
            if (g != 0) mark(measurer, if (g > 0) "+$g" else "−${-g}", tag, p.x, p.y - 22.dp.toPx())
            mark(measurer, freq(Curve.hz[i]), hz, p.x, size.height - 8.dp.toPx())
        }
    }
}

private const val BANDS = 5
private val MARGIN = 28.dp

private class Frame(
    val w: Float,
    h: Float,
    pad: Float,
) {
    val top = pad
    val bottom = h - pad
    val zero = (top + bottom) / 2
    private val k = (bottom - top) / (Curve.MAX - Curve.MIN)

    fun x(i: Int): Float = w * (2 * i + 1) / (2 * BANDS)

    fun y(db: Int): Float = zero - db * k

    fun db(y: Float): Int = ((zero - y) / k).roundToInt().coerceIn(Curve.MIN, Curve.MAX)
}

private fun trace(
    pts: List<Offset>,
    w: Float,
): Path {
    val all = listOf(Offset(0f, pts.first().y)) + pts + Offset(w, pts.last().y)
    return Path().apply {
        moveTo(all[0].x, all[0].y)
        for (i in 0 until all.lastIndex) {
            val p0 = all[maxOf(i - 1, 0)]
            val p1 = all[i]
            val p2 = all[i + 1]
            val p3 = all[minOf(i + 2, all.lastIndex)]
            cubicTo(
                p1.x + (p2.x - p0.x) / 6,
                p1.y + (p2.y - p0.y) / 6,
                p2.x - (p3.x - p1.x) / 6,
                p2.y - (p3.y - p1.y) / 6,
                p2.x,
                p2.y,
            )
        }
    }
}

private fun DrawScope.mark(
    measurer: TextMeasurer,
    text: String,
    style: TextStyle,
    x: Float,
    y: Float,
) {
    val r = measurer.measure(text, style)
    drawText(r, topLeft = Offset(x - r.size.width / 2f, y - r.size.height / 2f))
}

private fun freq(hz: Int): String =
    if (hz < 1_000) {
        "$hz"
    } else {
        val k = hz / 1_000.0
        (if (k % 1 == 0.0) "${k.toInt()}" else "$k".replace('.', ',')) + "k"
    }
