package gruvi.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gruvi.event.Ctx.From
import gruvi.infra.media.Deck
import gruvi.show.Cast
import gruvi.show.Show
import gruvi.track.Art
import gruvi.track.Track
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.LocalShell
import gruvi.ui.common.TrackMenu
import gruvi.ui.common.calm
import gruvi.ui.common.label
import gruvi.ui.common.position
import gruvi.ui.common.tone
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Chip
import gruvi.ui.kit.Ease
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Fab
import gruvi.ui.kit.Haze
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Poster
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Seek
import gruvi.ui.kit.Space
import gruvi.ui.kit.Swap
import gruvi.ui.kit.T
import gruvi.ui.kit.clock
import gruvi.ui.kit.reveal
import gruvi.ui.kit.tap
import gruvi.ui.res.R
import gruvi.ui.res.add_to
import gruvi.ui.res.added
import gruvi.ui.res.art_mode
import gruvi.ui.res.lyrics
import gruvi.ui.res.no_setlist
import gruvi.ui.res.no_setlist_sub
import gruvi.ui.res.now_playing
import gruvi.ui.res.setlist
import gruvi.util.soft
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import java.awt.Point
import java.awt.Toolkit
import java.awt.image.BufferedImage

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun Stage(close: () -> Unit) {
    val g = LocalGraph.current
    val sheets = LocalSheets.current
    val now by g.deck.now.collectAsState()
    val queue by g.deck.queue.collectAsState()
    var words by remember { mutableStateOf(false) }
    var moved by remember { mutableIntStateOf(0) }
    var idle by remember { mutableStateOf(false) }
    val shown = animateFloatAsState(if (idle) 0f else 1f, tween(500, easing = Ease), label = "chrome")
    LaunchedEffect(moved) {
        idle = false
        delay(2_500)
        idle = true
    }
    val t = now.track
    val show = t?.let(Show::of) == true
    val cast by produceState<Cast?>(null, t?.id) { value = t?.takeIf(Show::of)?.let { soft { g.scout.of(it) } } }
    Box(
        Modifier
            .fillMaxSize()
            .background(Kit.c.bg)
            .tap(press = 1f) {}
            .onPointerEvent(PointerEventType.Move) { moved++ }
            .pointerHoverIcon(if (idle) Hidden else PointerIcon.Default),
    ) {
        Haze(t?.art)
        Column(Modifier.fillMaxSize().padding(horizontal = Space.xxl, vertical = Space.l)) {
            Row(Modifier.fillMaxWidth().reveal(shown), verticalAlignment = Alignment.CenterVertically) {
                Btn(Icons.Down, close, bg = Kit.c.glass)
                Spacer(Modifier.weight(1f))
                T(stringResource(R.string.now_playing), style = Kit.t.sub, color = Kit.c.sub)
                Spacer(Modifier.weight(1f))
                Mode(words, show) { words = it }
                Spacer(Modifier.width(Space.s))
                Btn(Icons.More, { t?.let { sheets.open { TrackMenu(it, From.Other) } } }, bg = Kit.c.glass)
            }
            if (t == null) return@Column
            Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = Space.xl)) {
                if (words) {
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(48.dp)) {
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                            Box(Modifier.weight(1f, fill = false).aspectRatio(1f)) {
                                Poster(t.art, round = Radius.xl)
                            }
                            Spacer(Modifier.height(Space.xl))
                            Title(t, close)
                            Badges(t, close)
                        }
                        Box(Modifier.weight(1.3f).fillMaxHeight()) { if (show) Cues(cast) else Words(t, 34.sp) }
                    }
                } else {
                    Covers(queue, now.at, t, cast?.artists?.takeIf { it.isNotEmpty() }?.joinToString { it.name } ?: t.by)
                }
            }
            Dock(now, shown)
        }
        Hair(now.len, shown)
    }
}

private val Hidden =
    PointerIcon(
        Toolkit.getDefaultToolkit().createCustomCursor(BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB), Point(0, 0), "none"),
    )

@Composable
private fun Mode(
    words: Boolean,
    show: Boolean,
    pick: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Kit.c.glass)
            .padding(3.dp),
    ) {
        val modes = listOf(
            false to stringResource(R.string.art_mode),
            true to stringResource(if (show) R.string.setlist else R.string.lyrics),
        )
        modes.forEach { (k, label) ->
            T(
                label,
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (k == words) Kit.c.glass else Color.Transparent)
                    .tap(press = 0.95f, shape = CircleShape) { pick(k) }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                style = Kit.t.strong.copy(fontSize = 13.sp),
                color = if (k == words) Kit.c.text else Kit.c.sub,
            )
        }
    }
}

@Composable
private fun Cues(c: Cast?) {
    val g = LocalGraph.current
    val cues = c?.cues.orEmpty()
    if (cues.isEmpty()) return Empty(Icons.Mic, stringResource(R.string.no_setlist), stringResource(R.string.no_setlist_sub))
    val pos by position(g.deck, 1_000)
    val on = cues.indexOfLast { (it.at ?: Long.MAX_VALUE) <= pos }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 48.dp)) {
        itemsIndexed(cues) { i, cue ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.m))
                    .then(cue.at?.let { ms -> Modifier.tap(press = 0.98f, lit = false) { g.deck.seek(ms) } } ?: Modifier)
                    .padding(horizontal = Space.m, vertical = Space.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.l),
            ) {
                T(cue.at?.let(::clock) ?: "${i + 1}", Modifier.width(64.dp), style = Kit.t.sub, color = Kit.c.sub)
                T(cue.title, style = Kit.t.head, color = if (i == on) Kit.c.text else Kit.c.sub, lines = 2)
            }
        }
    }
}

@Composable
private fun Covers(
    queue: List<Track>,
    at: Int,
    t: Track,
    by: String,
) {
    val g = LocalGraph.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val size = minOf(maxHeight - 96.dp, 440.dp, maxWidth * 0.4f)
        Box(Modifier.fillMaxWidth().height(size).align(Alignment.TopCenter), contentAlignment = Alignment.Center) {
            val wide = Show.of(t)
            val reach = if (wide) 1.2f else 1f
            queue.getOrNull(at - 1)?.let { Peek(it.art, size, -reach) { g.deck.prev() } }
            queue.getOrNull(at + 1)?.let { Peek(it.art, size, reach) { g.deck.next() } }
            Box(
                Modifier
                    .size(if (wide) size * 1.5f else size, if (wide) size * 1.5f * 9f / 16f else size)
                    .shadow(32.dp, RoundedCornerShape(Radius.xl)),
            ) { Poster(t.art, round = Radius.xl, ratio = if (wide) 16f / 9f else 1f) }
        }
        Column(
            Modifier.align(Alignment.BottomCenter).widthIn(max = 640.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            T(
                t.title,
                style = Kit.t.big.copy(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.ExtraBold),
                align = TextAlign.Center,
            )
            T(by, style = Kit.t.body.copy(fontSize = 17.sp), color = Kit.c.sub, align = TextAlign.Center)
        }
    }
}

@Composable
private fun Peek(
    art: Art?,
    size: Dp,
    side: Float,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(size)
            .graphicsLayer {
                translationX = side * size.toPx() * 1.02f
                scaleX = 0.62f
                scaleY = 0.62f
                alpha = 0.5f
            }.tap(press = 0.97f, shape = RoundedCornerShape(Radius.xl), onClick = onClick),
    ) { Poster(art, round = Radius.xl) }
}

@Composable
private fun ColumnScope.Dock(
    now: Deck.Now,
    shown: State<Float>,
) {
    val g = LocalGraph.current
    val shell = LocalShell.current
    val nav = LocalNav.current
    val pos by position(g.deck)
    Column(
        Modifier
            .align(Alignment.CenterHorizontally)
            .widthIn(max = 760.dp)
            .fillMaxWidth()
            .reveal(shown)
            .clip(RoundedCornerShape(Radius.xl))
            .background(Kit.c.scrim)
            .padding(horizontal = Space.xl, vertical = Space.m),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            T(clock(pos), style = Kit.t.tiny, color = Kit.c.sub)
            Seek(pos, now.len, g.deck::seek, Modifier.weight(1f))
            T(clock(now.len), style = Kit.t.tiny, color = Kit.c.sub)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f)) {
                Btn(Icons.Shuffle, g.deck::shuffle, size = 40.dp, glyph = 20.dp, tint = if (now.shuffle) Kit.c.text else Kit.c.sub)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.l)) {
                Btn(Icons.PrevFill, g.deck::prev, size = 44.dp, glyph = 24.dp)
                Fab(if (now.playing) Icons.PauseFill else Icons.PlayFill, g.deck::toggle, size = 60.dp, swap = Swap.Turn)
                Btn(Icons.NextFill, g.deck::next, size = 44.dp, glyph = 24.dp)
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                Btn(
                    if (now.repeat == Deck.ONE) Icons.RepeatOne else Icons.Repeat,
                    g.deck::repeat,
                    size = 40.dp,
                    glyph = 20.dp,
                    tint = if (now.repeat == Deck.OFF) Kit.c.sub else Kit.c.text,
                )
                Btn(Icons.Queue, {
                    shell.full = false
                    nav.go(Key.Queue)
                }, size = 40.dp, glyph = 20.dp, tint = Kit.c.sub)
            }
        }
    }
}

@Composable
private fun BoxScope.Hair(
    len: Long,
    shown: State<Float>,
) {
    val g = LocalGraph.current
    val pos by position(g.deck, 1_000)
    Box(
        Modifier
            .align(Alignment.BottomStart)
            .fillMaxWidth(if (len > 0) (pos.toFloat() / len).coerceIn(0f, 1f) else 0f)
            .height(3.dp)
            .graphicsLayer { alpha = 1f - shown.value }
            .background(Kit.c.text),
    )
}

@Composable
internal fun Title(
    t: Track,
    close: () -> Unit,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val liked by remember(t.id) { g.lib.liked(t.id) }.collectAsState(false)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            T(t.title, style = Kit.t.title)
            T(
                t.by,
                Modifier.tap {
                    t.artists.firstOrNull { it.id != null }?.let {
                        close()
                        nav.go(Key.Artist(it.id!!.v, it.name))
                    }
                },
                style = Kit.t.strong,
                color = Kit.c.sub,
            )
        }
        Btn(if (liked) Icons.Liked else Icons.Heart, {
            g.bg.launch {
                g.lib.like(t, !liked)
                g.tracker.like(t, !liked)
            }
        }, swap = Swap.Pop)
    }
}

@Composable
internal fun Badges(
    t: Track,
    close: () -> Unit,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val health by g.health.state.collectAsState()
    val now by g.deck.now.collectAsState()
    val lists by remember { g.lib.lists() }.collectAsState(emptyList())
    var added by remember(t.id) { mutableStateOf(false) }
    val target =
        now.ref
            ?.toLongOrNull()
            ?.takeIf { now.from == From.Smart }
            ?.let { r -> lists.firstOrNull { it.id.v == r } }
    FlowRow(
        Modifier.padding(top = Space.m),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        verticalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        if (target != null) {
            Chip(
                if (added) stringResource(R.string.added) else stringResource(R.string.add_to, target.name),
                icon = if (added) Icons.Check else Icons.AddCircle,
                tone = Kit.c.ok,
                onClick = {
                    if (!added) g.bg.launch { g.lib.add(target.id, t) }
                    added = true
                },
            )
        }
        if (!calm(health)) {
            Chip(label(health), tone = tone(health), onClick = {
                close()
                nav.go(Key.Diag)
            })
        }
    }
}
