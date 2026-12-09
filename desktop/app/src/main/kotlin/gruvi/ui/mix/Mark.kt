package gruvi.ui.mix

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import gruvi.mix.Mix
import gruvi.tint.Tint
import gruvi.ui.kit.Frost
import gruvi.ui.kit.Glow
import gruvi.ui.kit.Scene
import gruvi.ui.kit.orb
import gruvi.ui.kit.slab
import gruvi.ui.kit.tint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private val white = Color(0xFFFFFCF5)

private class Hue(
    val light: Color,
    val deep: Color,
    val glow: Color,
    val alpha: Float,
    val ink: Color?,
) {
    fun span(
        x: Float,
        y: Float,
        r: Float,
    ): Brush = Brush.linearGradient(listOf(light, deep), Offset(x - r, y - r), Offset(x + r, y + r))

    fun mark(
        x: Float,
        y: Float,
        r: Float,
    ): Brush = ink?.let { SolidColor(it) } ?: span(x, y, r)

    fun at(
        x: Float,
        y: Float,
    ) = Glow(Offset(x, y), glow, alpha)
}

private val graphite = Hue(Color.White, Color(0xFF8F8D88), white, 0.35f, white)

private fun hue(t: Tint?): Hue {
    val c = Color(t?.tone ?: return graphite)
    return Hue(lerp(c, Color.White, 0.45f), c, lerp(c, Color.White, 0.15f), 0.75f, null)
}

private fun union(vararg p: Path) = p.reduce { a, b -> Path.combine(PathOperation.Union, a, b) }

private fun sparkle(
    x: Float,
    y: Float,
    r: Float,
) = Path().apply {
    val k = r * 0.22f
    val n = k * 0.4f
    moveTo(x, y - r)
    cubicTo(x + n, y - k, x + k, y - n, x + r, y)
    cubicTo(x + k, y + n, x + n, y + k, x, y + r)
    cubicTo(x - n, y + k, x - k, y + n, x - r, y)
    cubicTo(x - k, y - n, x - n, y - k, x, y - r)
    close()
}

private fun burst(
    x: Float,
    y: Float,
    outer: Float,
    inner: Float,
    n: Int,
) = Path().apply {
    for (i in 0 until n * 2) {
        val a = PI * i / n - PI / 2
        val r = if (i % 2 == 0) outer else inner
        val px = x + r * cos(a).toFloat()
        val py = y + r * sin(a).toFloat()
        if (i == 0) moveTo(px, py) else lineTo(px, py)
    }
    close()
}

private fun heart(
    x: Float,
    y: Float,
    s: Float,
) = Path().apply {
    fun px(v: Float) = x + v * s

    fun py(v: Float) = y + v * s
    moveTo(px(0f), py(-0.55f))
    cubicTo(px(0f), py(-0.9f), px(-0.35f), py(-1.05f), px(-0.6f), py(-1f))
    cubicTo(px(-0.95f), py(-0.92f), px(-1.1f), py(-0.55f), px(-1f), py(-0.2f))
    cubicTo(px(-0.85f), py(0.3f), px(-0.2f), py(0.7f), px(0f), py(0.95f))
    cubicTo(px(0.2f), py(0.7f), px(0.85f), py(0.3f), px(1f), py(-0.2f))
    cubicTo(px(1.1f), py(-0.55f), px(0.95f), py(-0.92f), px(0.6f), py(-1f))
    cubicTo(px(0.35f), py(-1.05f), px(0f), py(-0.9f), px(0f), py(-0.55f))
    close()
}

private fun stadium(
    a: Offset,
    b: Offset,
    r: Float,
): Path {
    val d = b - a
    val len = hypot(d.x, d.y)
    val n = Offset(-d.y / len * r, d.x / len * r)
    val body =
        Path().apply {
            moveTo((a + n).x, (a + n).y)
            lineTo((b + n).x, (b + n).y)
            lineTo((b - n).x, (b - n).y)
            lineTo((a - n).x, (a - n).y)
            close()
        }
    return union(orb(a.x, a.y, r), orb(b.x, b.y, r), body)
}

private fun arrow(vararg p: Float) =
    Path().apply {
        moveTo(p[0], p[1])
        lineTo(p[2], p[3])
        lineTo(p[4], p[5])
        close()
    }

private fun disc(h: Hue): Scene {
    val c = Offset(106f, 52f)
    val groove = Color.Black.copy(alpha = 0.16f)
    return Scene(
        listOf(slab(24f, 38f, 100f, 110f, 16f)),
        listOf(h.at(98f, 60f)),
        back = {
            drawCircle(h.span(c.x, c.y, 34f), 34f, c)
            drawCircle(groove, 27f, c, style = Stroke(1.4f))
            drawCircle(groove, 20f, c, style = Stroke(1.4f))
            drawCircle(white.copy(alpha = 0.45f), 10f, c)
            drawCircle(Color.Black.copy(alpha = 0.5f), 2.6f, c)
        },
        front = { drawCircle(white.copy(alpha = 0.14f), 22f, Offset(62f, 74f), style = Stroke(2f)) },
    )
}

private fun lens(h: Hue): Scene {
    val big = sparkle(114f, 36f, 28f)
    val left = sparkle(34f, 24f, 10f)
    val right = sparkle(140f, 76f, 7f)
    return Scene(
        listOf(union(orb(70f, 60f, 34f), stadium(Offset(97.5f, 87.5f), Offset(111.7f, 101.7f), 9f))),
        listOf(h.at(104f, 46f)),
        back = { drawPath(big, h.span(114f, 36f, 28f)) },
        front = {
            drawCircle(white.copy(alpha = 0.12f), 25f, Offset(70f, 60f), style = Stroke(2f))
            drawPath(left, h.mark(34f, 24f, 10f))
            drawPath(right, h.mark(140f, 76f, 7f))
        },
    )
}

private fun calendar(h: Hue): Scene {
    val seal = burst(116f, 42f, 27f, 20f, 12)
    val cells = listOf(40f, 62f, 84f).flatMap { x -> listOf(68f, 86f).map { y -> Offset(x, y) } }
    val day = Offset(84f, 86f)
    val cell = Size(14f, 11f)
    val round = CornerRadius(3.5f)
    return Scene(
        listOf(union(slab(26f, 44f, 114f, 108f, 16f), slab(44f, 32f, 55f, 54f, 5.5f), slab(85f, 32f, 96f, 54f, 5.5f))),
        listOf(h.at(108f, 58f)),
        back = {
            val b = h.span(116f, 42f, 27f)
            drawPath(seal, b)
            drawPath(seal, b, style = Stroke(2.4f, join = StrokeJoin.Round))
        },
        front = {
            cells.forEach {
                if (it == day) {
                    drawRoundRect(h.mark(it.x + 7f, it.y + 5.5f, 7f), it, cell, round)
                } else {
                    drawRoundRect(white.copy(alpha = 0.13f), it, cell, round)
                }
            }
        },
    )
}

private fun loop(h: Hue): Scene {
    val heads = listOf(arrow(66f, 48.5f, 78f, 54.5f, 66f, 60.5f), arrow(94f, 89.5f, 82f, 95.5f, 94f, 101.5f))
    return Scene(
        listOf(Path.combine(PathOperation.Difference, slab(20f, 46f, 138f, 104f, 29f), slab(43f, 63f, 115f, 87f, 12f))),
        listOf(h.at(112f, 54f)),
        back = { drawCircle(h.span(120f, 40f, 21f), 21f, Offset(120f, 40f)) },
        front = {
            heads.forEach {
                val b = h.mark(80f, 75f, 30f)
                drawPath(it, b)
                drawPath(it, b, style = Stroke(3f, join = StrokeJoin.Round))
            }
        },
    )
}

private fun clock(h: Hue): Scene {
    val love = heart(114f, 44f, 25f)
    val c = Offset(68f, 66f)
    val hand = white.copy(alpha = 0.55f)
    return Scene(
        listOf(orb(c.x, c.y, 38f)),
        listOf(h.at(104f, 52f)),
        back = { drawPath(love, h.span(114f, 42f, 26f)) },
        front = {
            drawLine(hand, c, Offset(68f, 44f), 4f, StrokeCap.Round)
            drawLine(hand, c, Offset(84f, 74f), 4f, StrokeCap.Round)
            drawCircle(white.copy(alpha = 0.7f), 3.5f, c)
        },
    )
}

private fun duo(h: Hue): Scene {
    val spark = sparkle(134f, 30f, 8f)
    return Scene(
        listOf(orb(60f, 70f, 31f), orb(102f, 70f, 31f)),
        listOf(h.at(82f, 56f)),
        back = { drawCircle(h.span(82f, 34f, 22f), 22f, Offset(82f, 34f)) },
        front = { drawPath(spark, h.mark(134f, 30f, 8f)) },
    )
}

private fun scene(
    kind: Mix.Kind,
    h: Hue,
): Scene =
    when (kind) {
        Mix.Kind.Weekly -> lens(h)
        Mix.Kind.Fresh -> calendar(h)
        Mix.Kind.Repeat -> loop(h)
        Mix.Kind.Again -> clock(h)
        Mix.Kind.Duo -> duo(h)
        else -> disc(h)
    }

@Composable
fun Mark(
    m: Mix,
    modifier: Modifier = Modifier,
) {
    val t = tint(m.items.firstOrNull()?.track?.art)
    Frost(remember(m.kind, t) { scene(m.kind, hue(t)) }, modifier)
}
