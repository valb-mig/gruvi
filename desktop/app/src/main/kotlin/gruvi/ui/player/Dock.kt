package gruvi.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import gruvi.infra.media.Deck
import gruvi.track.Track
import gruvi.ui.Flash
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.LocalShell
import gruvi.ui.Side
import gruvi.ui.common.calm
import gruvi.ui.common.label
import gruvi.ui.common.menu
import gruvi.ui.common.position
import gruvi.ui.common.tone
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Cover
import gruvi.ui.kit.Dot
import gruvi.ui.kit.Ease
import gruvi.ui.kit.Fab
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Haze
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Line
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Seek
import gruvi.ui.kit.Space
import gruvi.ui.kit.Swap
import gruvi.ui.kit.T
import gruvi.ui.kit.clock
import gruvi.ui.kit.reveal
import gruvi.ui.kit.tap
import gruvi.ui.res.R
import gruvi.ui.res.up_next
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private val SHUT = DpSize(380.dp, 64.dp)
private val OPEN = 380.dp
private val GAP = 32.dp
private val CURVE = 20.dp
private val NEAR = 24.dp
private val RIM = Space.s
private val FADE = 64.dp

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
        lineTo(b.right, b.bottom - r)
        arcTo(Rect(b.right, b.bottom - 2 * r, b.right + 2 * r, b.bottom), 180f, -90f, false)
    }
}

private fun DrawScope.line(b: Rect) {
    val r = CURVE.toPx()
    val fade = r * 1.5f
    drawIntoCanvas { c ->
        c.saveLayer(size.toRect(), Paint())
        drawPath(rim(b, r, Radius.xl.toPx()), edge, style = Stroke(2.dp.toPx()))
        val left = Brush.horizontalGradient(0f to Color.Transparent, 1f to Color.Black, startX = b.left, endX = b.left + fade)
        val low = Brush.verticalGradient(0f to Color.Black, 1f to Color.Transparent, startY = b.bottom - fade, endY = b.bottom)
        drawRect(left, blendMode = BlendMode.DstIn)
        drawRect(low, blendMode = BlendMode.DstIn)
        c.restore()
    }
}

private fun Modifier.melt(top: Dp): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val end = size.width - FADE.toPx()
        drawRect(Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black, endY = top.toPx()), blendMode = BlendMode.DstIn)
        drawRect(Brush.horizontalGradient(0f to Color.Black, 1f to Color.Transparent, startX = end), blendMode = BlendMode.DstIn)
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
    ): Outline =
        Outline.Generic(
            rim(rect, r, round).apply {
                lineTo(rect.right + r, size.height)
                lineTo(0f, size.height)
                lineTo(0f, rect.top - r)
                close()
            },
        )
}

private fun Density.frame(
    size: Size,
    f: Float,
): Rect {
    val x = RIM.toPx()
    val bottom = size.height - x
    return Rect(x, lerp(bottom - SHUT.height.toPx(), GAP.toPx(), f), x + lerp(SHUT.width.toPx(), OPEN.toPx(), f), bottom)
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun Dock(modifier: Modifier = Modifier) {
    val g = LocalGraph.current
    val shell = LocalShell.current
    val now by g.deck.now.collectAsState()
    val t = now.track ?: return
    val hover = remember { MutableInteractionSource() }
    val near by hover.collectIsHoveredAsState()
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(near) {
        if (!near) {
            delay(300)
            open = false
        }
    }
    val k = animateFloatAsState(if (open) 1f else 0f, tween(320), label = "dock")
    val wide by remember { derivedStateOf { k.value > 0f } }
    val shut by remember { derivedStateOf { k.value < 1f } }
    BoxWithConstraints(modifier) {
        val w = (if (wide) OPEN else SHUT.width) + RIM + CURVE
        val room = maxHeight
        val h = if (wide) room else SHUT.height + RIM + CURVE
        Box(
            Modifier
                .hoverable(hover)
                .padding(end = NEAR)
                .then(if (wide) Modifier else Modifier.wheel(g.deck) { shell.flash = Flash(Flash.Kind.Level, it) }),
        ) {
            Box(
                Modifier
                    .size(w, h)
                    .graphicsLayer {
                        shape = Notch(frame(size, k.value), CURVE.toPx(), Radius.xl.toPx())
                        clip = true
                    }.background(Kit.c.bg)
                    .drawWithContent {
                        drawContent()
                        line(frame(size, k.value))
                    },
            ) {
                if (wide) {
                    Box(Modifier.align(Alignment.BottomStart).size(OPEN + RIM, room - GAP).graphicsLayer { alpha = k.value }) {
                        Full(t, now)
                    }
                }
                if (shut) {
                    Box(
                        Modifier.align(Alignment.BottomStart).size(SHUT.width + RIM, SHUT.height + RIM).graphicsLayer {
                            alpha = 1f - k.value
                        },
                    ) {
                        Shut(t, now) { open = true }
                    }
                }
            }
        }
    }
}

private val next =
    (fadeIn(tween(260, 120)) + slideInHorizontally(tween(260, 120, Ease)) { it / 16 })
        .togetherWith(fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { -it / 16 })

@Composable
private fun Shut(
    t: Track,
    now: Deck.Now,
    onOpen: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Haze(t.art, Modifier.matchParentSize().melt(SHUT.height + RIM))
        Row(
            Modifier.fillMaxSize().padding(start = RIM + Space.s, end = Space.s, bottom = RIM),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            AnimatedContent(
                t,
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(Radius.s))
                    .tap(press = 0.98f, lit = false, onClick = onOpen)
                    .padding(Space.xs),
                transitionSpec = { next },
                contentKey = { it.id },
                label = "track",
            ) { s ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                    Box(contentAlignment = Alignment.Center) {
                        Cover(s.art, 40.dp, Modifier.alpha(if (now.playing) 1f else 0.4f))
                        if (!now.playing) Glyph(Icons.PauseFill, size = 18.dp)
                    }
                    Column(Modifier.weight(1f)) {
                        T(s.title, style = Kit.t.strong.copy(fontWeight = FontWeight.Bold))
                        T(s.by, style = Kit.t.sub, color = Kit.c.sub)
                    }
                }
            }
            Knobs(now)
        }
    }
}

@Composable
private fun Full(
    t: Track,
    now: Deck.Now,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val shell = LocalShell.current
    val queue by g.deck.queue.collectAsState()
    val next = queue.withIndex().drop(now.at + 1)
    val shown = remember { mutableStateOf(1f) }
    Box(Modifier.fillMaxSize()) {
        Haze(t.art, Modifier.matchParentSize().melt(FADE))
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = Space.m + RIM, end = Space.l, top = Space.l, bottom = Space.l + RIM),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item {
                Column(Modifier.padding(bottom = Space.l), verticalArrangement = Arrangement.spacedBy(Space.l)) {
                    Box(
                        Modifier.fillMaxWidth().aspectRatio(1f).tap(press = 0.98f, shape = RoundedCornerShape(Radius.l)) {
                            shell.full = !shell.full
                        },
                    ) {
                        Cover(t.art, OPEN - Space.m - Space.l, round = Radius.l)
                    }
                    Who(t, shown)
                    Track(now)
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Toggle(Icons.Mic, Side.Words)
                        Controls(now, shown)
                        Btn(
                            Icons.Queue,
                            { nav.go(Key.Queue) },
                            size = 36.dp,
                            glyph = 18.dp,
                            tint = if (nav.top == Key.Queue) Kit.c.text else Kit.c.sub,
                        )
                    }
                }
            }
            if (next.isNotEmpty()) {
                item {
                    val label = Kit.t.sub.copy(fontWeight = FontWeight.SemiBold)
                    T(stringResource(R.string.up_next), Modifier.padding(horizontal = Space.xs), style = label, color = Kit.c.sub)
                }
                items(next) { (i, x) -> Line(x.title, x.by, { g.deck.jump(i) }, art = x.art, long = menu(x)) }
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
        }, size = 36.dp, glyph = 18.dp, tint = Kit.c.text, swap = Swap.Pop)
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
        Keys(now, 40.dp, 48.dp, 20.dp, Space.xs)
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
private fun Keys(
    now: Deck.Now,
    step: Dp,
    play: Dp,
    glyph: Dp,
    gap: Dp,
    modifier: Modifier = Modifier,
) {
    val g = LocalGraph.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(gap)) {
        Btn(Icons.PrevFill, g.deck::prev, size = step, glyph = glyph)
        Fab(if (now.playing) Icons.PauseFill else Icons.PlayFill, g.deck::toggle, size = play, swap = Swap.Turn)
        Btn(Icons.NextFill, g.deck::next, size = step, glyph = glyph)
    }
}

@Composable
private fun Knobs(now: Deck.Now) {
    val icon = remember { MutableInteractionSource() }
    val bar = remember { MutableInteractionSource() }
    val onIcon by icon.collectIsHoveredAsState()
    val onBar by bar.collectIsHoveredAsState()
    var vol by remember { mutableStateOf(false) }
    LaunchedEffect(onIcon, onBar) {
        if (onIcon) {
            vol = true
        } else if (!onBar) {
            delay(250)
            vol = false
        }
    }
    val k = animateFloatAsState(if (vol) 1f else 0f, tween(180), label = "knobs")
    val bare by remember { derivedStateOf { k.value > 0f } }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(contentAlignment = Alignment.Center) {
            Keys(now, 32.dp, 36.dp, 17.dp, 2.dp, Modifier.graphicsLayer { alpha = 1f - k.value })
            if (bare) Level(Modifier.width(96.dp).hoverable(bar).graphicsLayer { alpha = k.value })
        }
        Mute(Modifier.hoverable(icon), size = 32.dp, glyph = 18.dp)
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
