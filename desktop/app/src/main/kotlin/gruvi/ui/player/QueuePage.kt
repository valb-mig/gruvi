package gruvi.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import gruvi.infra.media.Deck
import gruvi.track.Track
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.LocalShell
import gruvi.ui.common.ListPick
import gruvi.ui.common.facts
import gruvi.ui.common.menu
import gruvi.ui.common.position
import gruvi.ui.kit.Action
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Cover
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Ghost
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Haze
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Line
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Poster
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Seek
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.clock
import gruvi.ui.kit.reveal
import gruvi.ui.kit.shown
import gruvi.ui.kit.tap
import gruvi.ui.res.R
import gruvi.ui.res.add_list
import gruvi.ui.res.home_empty_sub
import gruvi.ui.res.now_playing
import gruvi.ui.res.past_less
import gruvi.ui.res.past_more
import gruvi.ui.res.queue
import gruvi.ui.res.queue_empty
import gruvi.ui.res.queue_past
import gruvi.ui.res.up_next
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private val STAGE = 340.dp
private val MIST = 640.dp
private val WIDE = 900.dp
private val MAX = 1180.dp
private const val PAST = 0.45f
private const val RECENT = 3
private val GRIP = DpSize(20.dp, 32.dp)
private val card = RoundedCornerShape(Radius.m)

private val big
    @Composable get() = Kit.t.big.copy(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold)

@Stable
private class Drag {
    var from by mutableIntStateOf(-1)
    var dy by mutableFloatStateOf(0f)
    var step by mutableFloatStateOf(1f)
    private var lo = 0
    private var hi = 0
    val to by derivedStateOf { if (from < 0) -1 else (from + (dy / step).roundToInt()).coerceIn(lo, hi) }

    fun start(
        i: Int,
        first: Int,
        last: Int,
    ) {
        lo = first
        hi = last
        dy = 0f
        from = i
    }

    fun end(): Pair<Int, Int>? {
        val r = (from to to).takeIf { from >= 0 && to != from }
        from = -1
        dy = 0f
        return r
    }
}

@Composable
fun QueuePage() {
    val g = LocalGraph.current
    val q by g.deck.queue.collectAsState()
    val now by g.deck.now.collectAsState()
    BoxWithConstraints(Modifier.fillMaxSize().background(Kit.c.bg), contentAlignment = Alignment.TopCenter) {
        val wide = maxWidth >= WIDE
        val bg = Kit.c.bg
        now.track?.let { t ->
            Haze(
                t.art,
                Modifier.fillMaxWidth().height(MIST).drawWithContent {
                    drawContent()
                    drawRect(Brush.verticalGradient(0.3f to Color.Transparent, 1f to bg))
                },
            )
        }
        Row(
            Modifier.widthIn(max = MAX).fillMaxHeight().padding(horizontal = Space.xl),
            horizontalArrangement = Arrangement.spacedBy(48.dp),
        ) {
            val t = now.track
            if (wide && t != null) Stage(t, now, Modifier.width(STAGE).padding(top = Space.xxl))
            Queue(q, now, !wide, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Stage(
    t: Track,
    now: Deck.Now,
    modifier: Modifier,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val shell = LocalShell.current
    val sheets = LocalSheets.current
    val pos by position(g.deck)
    val artist = t.artists.firstOrNull { it.id != null }
    val face = face(t)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Space.l)) {
        Poster(
            t.art,
            Modifier.tap(press = 0.99f, shape = RoundedCornerShape(Radius.xl), long = menu(t)) { shell.full = true },
            round = Radius.xl,
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Glyph(Icons.Wave, size = 14.dp, tint = Kit.c.sub)
                T(stringResource(R.string.now_playing), style = Kit.t.sub.copy(fontWeight = FontWeight.SemiBold), color = Kit.c.sub)
            }
            T(t.title, style = big, lines = 2)
            Column(Modifier.padding(top = Space.xs), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Row(
                    artist?.let { a -> Modifier.tap(lit = false) { nav.go(Key.Artist(a.id!!.v, a.name)) } } ?: Modifier,
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                ) {
                    Cover(face, 24.dp, circle = true)
                    T(t.by, style = Kit.t.body, color = Kit.c.sub)
                }
                t.album?.let { a ->
                    Row(
                        a.id?.let { id -> Modifier.tap(lit = false) { nav.go(Key.Album(id.v, a.title)) } } ?: Modifier,
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Glyph(Icons.Disc, size = 15.dp, tint = Kit.c.sub)
                        T(a.title, style = Kit.t.sub, color = Kit.c.sub)
                    }
                }
            }
        }
        Seek(pos, now.len, g.deck::seek, Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            Love(t, Kit.c.glass)
            Action(stringResource(R.string.add_list), { sheets.open { ListPick(t) } }, icon = Icons.ListAdd, bg = Kit.c.glass)
            Btn(Icons.More, menu(t), size = 40.dp, glyph = 18.dp, bg = Kit.c.glass)
        }
    }
}

@Composable
private fun Queue(
    q: List<Track>,
    now: Deck.Now,
    lone: Boolean,
    modifier: Modifier,
) {
    val g = LocalGraph.current
    val at = now.at
    val next = q.drop(at + 1)
    val drag = remember { Drag() }
    var all by remember { mutableStateOf(false) }
    LazyColumn(modifier.fillMaxHeight(), contentPadding = PaddingValues(top = Space.xxl, bottom = Pad.calculateBottomPadding())) {
        item {
            Column(Modifier.padding(start = Space.l, bottom = Space.l), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                T(stringResource(R.string.queue), style = big)
                if (next.isNotEmpty()) T(facts(next), style = Kit.t.sub, color = Kit.c.sub)
            }
        }
        if (q.isEmpty()) {
            item { Empty(Icons.Queue, stringResource(R.string.queue_empty), stringResource(R.string.home_empty_sub)) }
        }
        if (at > 0) {
            val from = if (all) 0 else (at - RECENT).coerceAtLeast(0)
            item {
                Label(stringResource(R.string.queue_past)) {
                    if (at > RECENT) {
                        val text = if (all) stringResource(R.string.past_less) else stringResource(R.string.past_more, from)
                        T(text, Modifier.tap(lit = false) { all = !all }, style = Kit.t.sub, color = Kit.c.faint)
                    }
                }
            }
            itemsIndexed(q.subList(from, at), key = { j, t -> "p${from + j}${t.id.v}" }) { j, t ->
                Line(t.title, t.by, {
                    g.deck.jump(from + j)
                }, Modifier.alpha(PAST), art = t.art, lead = { Gap() }, trail = { More(t) }, long = menu(t))
            }
        }
        if (lone) {
            now.track?.let { t ->
                item { Line(t.title, t.by, {}, art = t.art, active = true, lead = { Gap() }, trail = { More(t) }, long = menu(t)) }
            }
        }
        if (next.isNotEmpty()) {
            item { Label(stringResource(R.string.up_next)) }
            itemsIndexed(next, key = { j, t -> "n${at + 1 + j}${t.id.v}" }) { j, t ->
                Next(t, at + 1 + j, q.lastIndex, at + 1, drag)
            }
        }
    }
}

@Composable
private fun Label(
    text: String,
    end: @Composable () -> Unit = {},
) = Row(
    Modifier.fillMaxWidth().padding(start = Space.l, end = Space.l, top = Space.l, bottom = Space.s),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
) {
    T(text, style = Kit.t.sub.copy(fontWeight = FontWeight.SemiBold), color = Kit.c.sub)
    end()
}

@Composable
private fun Next(
    t: Track,
    i: Int,
    last: Int,
    first: Int,
    drag: Drag,
) {
    val g = LocalGraph.current
    val src = remember { MutableInteractionSource() }
    val shown = src.shown()
    val lifted = drag.from == i
    val to = drag.to
    val shift =
        when {
            drag.from < 0 || lifted -> 0f
            drag.from < to && i in (drag.from + 1)..to -> -drag.step
            drag.from > to && i in to until drag.from -> drag.step
            else -> 0f
        }
    val move by animateFloatAsState(shift, tween(160), label = "shift")
    val span by rememberUpdatedState(first to last)
    val grab =
        remember(i) {
            Modifier.pointerInput(i) {
                detectDragGestures(
                    onDragStart = { drag.start(i, span.first, span.second) },
                    onDrag = { change, d ->
                        change.consume()
                        drag.dy += d.y
                    },
                    onDragEnd = { drag.end()?.let { (a, b) -> g.deck.move(a, b) } },
                    onDragCancel = { drag.end() },
                )
            }
        }
    val raised = Kit.c.raised
    Line(
        t.title,
        t.by,
        { g.deck.jump(i) },
        Modifier
            .zIndex(if (lifted) 1f else 0f)
            .onSizeChanged { drag.step = it.height.toFloat() }
            .graphicsLayer {
                translationY = if (lifted) drag.dy else move
                if (lifted) {
                    scaleX = 1.015f
                    scaleY = 1.015f
                    shadowElevation = 12.dp.toPx()
                    shape = card
                }
            }.background(if (lifted) raised else Color.Transparent, card)
            .hoverable(src),
        art = t.art,
        lead = {
            Box(
                Modifier
                    .size(GRIP)
                    .graphicsLayer { alpha = if (lifted) 1f else shown.value }
                    .then(grab),
                contentAlignment = Alignment.Center,
            ) {
                Glyph(Icons.Grip, size = 14.dp, tint = Kit.c.faint)
            }
        },
        trail = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                t.ms?.let { T(clock(it), style = Kit.t.sub, color = Kit.c.sub) }
                Ghost(Icons.Close, { g.deck.drop(i) }, Modifier.reveal(shown))
                More(t)
            }
        },
        long = menu(t),
    )
}

@Composable
private fun More(t: Track) = Ghost(Icons.More, menu(t))

@Composable
private fun Gap() = Spacer(Modifier.size(GRIP))
