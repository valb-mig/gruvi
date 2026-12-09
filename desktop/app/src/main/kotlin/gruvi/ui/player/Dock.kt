package gruvi.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import gruvi.infra.media.Deck
import gruvi.track.Track
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.LocalShell
import gruvi.ui.Side
import gruvi.ui.common.calm
import gruvi.ui.common.label
import gruvi.ui.common.position
import gruvi.ui.common.tone
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Cover
import gruvi.ui.kit.Dot
import gruvi.ui.kit.Fab
import gruvi.ui.kit.Haze
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Line
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Seek
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.clock
import gruvi.ui.kit.reveal
import gruvi.ui.kit.tap
import gruvi.ui.res.R
import gruvi.ui.res.up_next
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private val SHUT = 72.dp
private val OPEN = 340.dp
private val TALL = 148.dp
private val LIFT = 124.dp
private val GAP = 32.dp
private val CURVE = 20.dp
private val NEAR = 24.dp
private const val NEXT = 4

private val edge = Color(0x24FFFCF5)

private fun rim(
    b: Rect,
    r: Float,
    round: Float,
): Path {
    val c = minOf(round, b.width / 2, b.height / 2)
    return Path().apply {
        moveTo(b.left, b.top - r)
        arcTo(Rect(b.left, b.top - 2 * r, b.left + 2 * r, b.top), 180f, -90f, false)
        lineTo(b.right - c, b.top)
        arcTo(Rect(b.right - 2 * c, b.top, b.right, b.top + 2 * c), 270f, 90f, false)
        lineTo(b.right, b.bottom - c)
        arcTo(Rect(b.right - 2 * c, b.bottom - 2 * c, b.right, b.bottom), 0f, 90f, false)
        lineTo(b.left + r, b.bottom)
        arcTo(Rect(b.left, b.bottom, b.left + 2 * r, b.bottom + 2 * r), 270f, -90f, false)
    }
}

private class Notch(
    private val rect: Rect,
    private val r: Float,
    private val round: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline = Outline.Generic(rim(rect, r, round).apply { close() })
}

private fun Density.frame(
    size: Size,
    wide: Boolean,
    f: Float,
): Rect {
    val r = CURVE.toPx()
    val bottom = size.height - r
    val shut = bottom - if (wide) (LIFT - GAP).toPx() else 0f
    return Rect(0f, lerp(shut - TALL.toPx(), r, f), lerp(SHUT.toPx(), size.width, f), lerp(shut, bottom, f))
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun Dock(modifier: Modifier = Modifier) {
    val g = LocalGraph.current
    val now by g.deck.now.collectAsState()
    val t = now.track ?: return
    val hover = remember { MutableInteractionSource() }
    val near by hover.collectIsHoveredAsState()
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(near) {
        delay(if (near) 120 else 300)
        open = near
    }
    val k = animateFloatAsState(if (open) 1f else 0f, tween(320), label = "dock")
    val wide by remember { derivedStateOf { k.value > 0f } }
    BoxWithConstraints(modifier) {
        val room = (maxHeight - GAP * 2).coerceAtLeast(TALL)
        val w = if (wide) OPEN else SHUT
        val h = if (wide) room else TALL
        Box(
            Modifier
                .padding(bottom = (if (wide) GAP else LIFT) - CURVE)
                .hoverable(hover)
                .padding(end = NEAR)
                .onPointerEvent(PointerEventType.Scroll) { e ->
                    val dy = e.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                    if (dy != 0f) g.deck.volume(g.deck.now.value.volume - (dy * 5).toInt())
                },
        ) {
            Box(
                Modifier
                    .size(w, h + CURVE * 2)
                    .graphicsLayer {
                        shape = Notch(frame(size, wide, if (wide) k.value else 0f), CURVE.toPx(), Radius.xl.toPx())
                        clip = true
                    }.background(Kit.c.bg)
                    .drawWithContent {
                        drawContent()
                        val line = 1.dp.toPx()
                        drawPath(
                            rim(frame(size, wide, if (wide) k.value else 0f), CURVE.toPx(), Radius.xl.toPx()), edge,
                            style = Stroke(
                                line * 2,
                            ),
                        )
                    },
            ) {
                if (wide) {
                    Box(Modifier.offset(y = CURVE).size(OPEN, room).graphicsLayer { alpha = k.value }) { Full(t, now) }
                }
                val top = if (wide) CURVE + room - (LIFT - GAP) - TALL else CURVE
                Box(Modifier.offset(y = top).size(SHUT, TALL).graphicsLayer { alpha = 1f - k.value }) { Shut(t, now) }
            }
        }
    }
}

@Composable
private fun Shut(
    t: Track,
    now: Deck.Now,
) {
    val g = LocalGraph.current
    val shell = LocalShell.current
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(SHUT, 72.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .requiredSize(140.dp)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        val fade = Brush.radialGradient(listOf(Color.Black, Color.Transparent), radius = size.minDimension / 2)
                        drawRect(fade, blendMode = BlendMode.DstIn)
                    },
            ) { Haze(t.art) }
            Box(Modifier.tap(press = 0.95f) { shell.full = !shell.full }) { Cover(t.art, 48.dp, round = Radius.m) }
        }
        Fab(if (now.playing) Icons.PauseFill else Icons.PlayFill, g.deck::toggle, Modifier.padding(top = Space.xs), size = 36.dp)
    }
}

@Composable
private fun Full(
    t: Track,
    now: Deck.Now,
) {
    val g = LocalGraph.current
    val shell = LocalShell.current
    val queue by g.deck.queue.collectAsState()
    val next = queue.withIndex().drop(now.at + 1).take(NEXT)
    val shown = remember { mutableStateOf(1f) }
    Box(Modifier.fillMaxSize()) {
        Haze(t.art, Modifier.matchParentSize())
        Column(
            Modifier.fillMaxSize().padding(start = Space.m, end = Space.l, top = Space.l, bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f).tap(press = 0.98f) { shell.full = !shell.full }) {
                Cover(t.art, OPEN - Space.m - Space.l, round = Radius.l)
            }
            Who(t, shown)
            Track(now)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Toggle(Icons.Mic, Side.Words)
                Controls(now, shown)
                Toggle(Icons.Queue, Side.Queue)
            }
            if (next.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val label = Kit.t.sub.copy(fontWeight = FontWeight.SemiBold)
                    T(stringResource(R.string.up_next), Modifier.padding(horizontal = Space.xs), style = label, color = Kit.c.sub)
                    next.forEach { (i, x) -> Line(x.title, x.by, { g.deck.jump(i) }, art = x.art) }
                }
            }
        }
    }
}

@Composable
private fun Toggle(
    icon: ImageVector,
    side: Side,
) {
    val shell = LocalShell.current
    Btn(icon, { shell.toggle(side) }, size = 36.dp, glyph = 18.dp, tint = if (shell.side == side) Kit.c.text else Kit.c.sub)
}

@Composable
private fun Who(
    t: Track,
    shown: State<Float>,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val shell = LocalShell.current
    val health by g.health.state.collectAsState()
    val liked by remember(t.id) { g.lib.liked(t.id) }.collectAsState(false)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        Column(Modifier.weight(1f)) {
            T(t.title, style = Kit.t.head.copy(fontWeight = FontWeight.ExtraBold, fontSize = 22.sp))
            if (calm(health)) {
                T(
                    t.by,
                    Modifier.tap {
                        t.artists.firstOrNull { it.id != null }?.let {
                            shell.full = false
                            nav.go(Key.Artist(it.id!!.v, it.name))
                        }
                    },
                    style = Kit.t.body,
                    color = Kit.c.text.copy(alpha = 0.75f),
                )
            } else {
                Row(
                    Modifier.tap { nav.go(Key.Diag) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Dot(tone(health), 6)
                    T(label(health), style = Kit.t.tiny, color = tone(health))
                }
            }
        }
        Btn(
            Icons.Pip,
            { shell.mini = !shell.mini },
            Modifier.reveal(shown, shell.mini),
            size = 32.dp,
            glyph = 16.dp,
            tint = if (shell.mini) Kit.c.text else Kit.c.sub,
        )
        Btn(if (liked) Icons.Liked else Icons.Heart, {
            g.bg.launch {
                g.lib.like(t, !liked)
                g.tracker.like(t, !liked)
            }
        }, size = 36.dp, glyph = 18.dp, tint = Kit.c.text)
    }
}

@Composable
private fun Controls(
    now: Deck.Now,
    shown: State<Float>,
) {
    val g = LocalGraph.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
        Btn(
            Icons.Shuffle,
            g.deck::shuffle,
            Modifier.reveal(shown, now.shuffle),
            size = 32.dp,
            glyph = 16.dp,
            tint = if (now.shuffle) Kit.c.text else Kit.c.sub,
        )
        Btn(Icons.PrevFill, g.deck::prev, size = 40.dp, glyph = 20.dp)
        Fab(if (now.playing) Icons.PauseFill else Icons.PlayFill, g.deck::toggle, size = 48.dp)
        Btn(Icons.NextFill, g.deck::next, size = 40.dp, glyph = 20.dp)
        Btn(
            if (now.repeat == Deck.ONE) Icons.RepeatOne else Icons.Repeat,
            g.deck::repeat,
            Modifier.reveal(shown, now.repeat != Deck.OFF),
            size = 32.dp,
            glyph = 16.dp,
            tint = if (now.repeat == Deck.OFF) Kit.c.sub else Kit.c.text,
        )
    }
}

@Composable
private fun Track(now: Deck.Now) {
    val g = LocalGraph.current
    val pos by position(g.deck)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        T(clock(pos), Modifier.width(36.dp), style = Kit.t.tiny, color = Kit.c.sub)
        Seek(pos, now.len, g.deck::seek, Modifier.weight(1f))
        T(clock(now.len), Modifier.width(36.dp), style = Kit.t.tiny, color = Kit.c.sub)
    }
}
