package gruvi.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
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
import gruvi.ui.caps
import gruvi.ui.common.TrackMenu
import gruvi.ui.common.calm
import gruvi.ui.common.count
import gruvi.ui.common.label
import gruvi.ui.common.position
import gruvi.ui.common.tone
import gruvi.ui.kit.Action
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Chip
import gruvi.ui.kit.Cover
import gruvi.ui.kit.Ease
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Fab
import gruvi.ui.kit.Faces
import gruvi.ui.kit.Glyph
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
import gruvi.ui.mix.title
import gruvi.ui.res.R
import gruvi.ui.res.add_to
import gruvi.ui.res.added
import gruvi.ui.res.close
import gruvi.ui.res.next_up
import gruvi.ui.res.no_setlist
import gruvi.ui.res.no_setlist_sub
import gruvi.ui.res.queue_full
import gruvi.ui.res.songs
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
    val shell = LocalShell.current
    val sheets = LocalSheets.current
    val now by g.deck.now.collectAsState()
    val queue by g.deck.queue.collectAsState()
    var words by remember { mutableStateOf(false) }
    var moved by remember { mutableIntStateOf(0) }
    var idle by remember { mutableStateOf(false) }
    val shown = animateFloatAsState(if (idle) 0f else 1f, tween(500, easing = Ease), label = "chrome")
    LaunchedEffect(moved) {
        idle = false
        shell.still = false
        delay(2_500)
        idle = true
        shell.still = true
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
        Haze(t?.art, quiet = true)
        Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = Space.xl)) {
            Row(
                Modifier.fillMaxWidth().padding(end = (caps() - 36.dp).coerceAtLeast(0.dp)).reveal(shown),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s),
            ) {
                Action(stringResource(R.string.close), close, icon = Icons.Down, bg = Kit.c.glass)
                Spacer(Modifier.weight(1f))
                Btn(Icons.Mic, { words = !words }, size = 48.dp, bg = Kit.c.glass, tint = if (words) Kit.c.text else Kit.c.sub)
            }
            if (t == null) return@Column
            Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = Space.xl)) {
                val by = cast?.artists?.takeIf { it.isNotEmpty() }?.joinToString { it.name } ?: t.by
                Art(t, now, by, close, if (words) ({ if (show) Cues(cast) else Words(t, 30.sp) }) else null)
            }
            Next(queue, now, shown)
        }
        Hair(now.len, shown)
    }
}

private val Hidden =
    PointerIcon(
        Toolkit.getDefaultToolkit().createCustomCursor(BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB), Point(0, 0), "none"),
    )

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

private val huge
    @Composable get() = Kit.t.big.copy(fontSize = 56.sp, lineHeight = 62.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.6).sp)

private val mid
    @Composable get() = Kit.t.big.copy(fontSize = 36.sp, lineHeight = 42.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.9).sp)

@Composable
private fun Art(
    t: Track,
    now: Deck.Now,
    by: String,
    close: () -> Unit,
    lyrics: (@Composable () -> Unit)?,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = Show.of(t)
        val size = minOf(maxHeight, 460.dp, maxWidth * 0.35f)
        Row(
            Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(64.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(if (wide) size * 1.4f else size).shadow(32.dp, RoundedCornerShape(Radius.xl))) {
                Poster(t.art, round = Radius.xl, ratio = if (wide) 16f / 9f else 1f)
            }
            Column(
                Modifier.widthIn(max = 700.dp).then(if (lyrics != null) Modifier.fillMaxHeight() else Modifier),
                verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            ) {
                Name(t, by, close, lyrics != null)
                if (lyrics != null) Box(Modifier.weight(1f).fillMaxWidth()) { lyrics() } else Badges(t, close)
                Bar(now)
                Keys(now, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun Name(
    t: Track,
    by: String,
    close: () -> Unit,
    small: Boolean,
) {
    val nav = LocalNav.current
    val sheets = LocalSheets.current
    val go = { k: Key ->
        close()
        nav.go(k)
    }
    val artist = t.artists.firstOrNull { it.id != null }
    val face = face(t)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            T(t.title, Modifier.weight(1f).padding(top = Space.xs), style = if (small) mid else huge, lines = if (small) 1 else 2)
            Love(t, Kit.c.glass, 52.dp)
            Btn(Icons.More, { sheets.open { TrackMenu(t, From.Other) } }, size = 52.dp, glyph = 22.dp, bg = Kit.c.glass)
        }
        Row(
            artist?.let { a -> Modifier.tap(lit = false) { go(Key.Artist(a.id!!.v, a.name)) } } ?: Modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Cover(face, 48.dp, circle = true)
            T(by, style = Kit.t.title.copy(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold), color = Kit.c.sub)
        }
        if (!small) {
            Facts(t, go)
        }
    }
}

@Composable
private fun Facts(
    t: Track,
    go: (Key) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        t.ms?.let { Fact(Icons.Clock, clock(it)) }
        t.album?.let { a ->
            if (t.ms != null) T("•", style = Kit.t.sub, color = Kit.c.faint)
            Fact(Icons.Disc, a.title, a.id?.let { id -> { go(Key.Album(id.v, a.title)) } })
        }
    }
}

@Composable
private fun Fact(
    icon: ImageVector,
    text: String,
    onClick: (() -> Unit)? = null,
) {
    Row(
        onClick?.let { Modifier.tap(lit = false, onClick = it) } ?: Modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Glyph(icon, size = 20.dp, tint = Kit.c.sub)
        T(text, style = Kit.t.body.copy(fontSize = 17.sp, lineHeight = 22.sp), color = Kit.c.sub)
    }
}

@Composable
private fun Bar(now: Deck.Now) {
    val g = LocalGraph.current
    val pos by position(g.deck)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Seek(pos, now.len, g.deck::seek, Modifier.fillMaxWidth())
        Row {
            T(clock(pos), style = Kit.t.sub.copy(fontSize = 15.sp), color = Kit.c.sub)
            Spacer(Modifier.weight(1f))
            T(clock(now.len), style = Kit.t.sub.copy(fontSize = 15.sp), color = Kit.c.sub)
        }
    }
}

@Composable
private fun Keys(
    now: Deck.Now,
    modifier: Modifier = Modifier,
) {
    val g = LocalGraph.current
    Row(modifier, horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        Btn(Icons.Shuffle, g.deck::shuffle, size = 52.dp, glyph = 26.dp, tint = if (now.shuffle) Kit.c.text else Kit.c.sub)
        Btn(Icons.PrevFill, g.deck::prev, size = 60.dp, glyph = 32.dp)
        Fab(if (now.playing) Icons.PauseFill else Icons.PlayFill, g.deck::toggle, size = 88.dp, swap = Swap.Turn)
        Btn(Icons.NextFill, g.deck::next, size = 60.dp, glyph = 32.dp)
        Btn(
            if (now.repeat == Deck.ONE) Icons.RepeatOne else Icons.Repeat,
            g.deck::repeat,
            size = 52.dp,
            glyph = 26.dp,
            tint = if (now.repeat == Deck.OFF) Kit.c.sub else Kit.c.text,
        )
    }
}

@Composable
private fun ColumnScope.Next(
    queue: List<Track>,
    now: Deck.Now,
    shown: State<Float>,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val shell = LocalShell.current
    val mixes by remember { g.mixes.mixes() }.collectAsState(null)
    val next = queue.drop(now.at + 1)
    val heads = next.take(12).mapNotNull { s -> s.artists.firstOrNull { it.id != null } }.distinctBy { it.id }.take(4)
    val faces by produceState(heads.map { it.art }, heads.map { it.id }) {
        value = soft { g.photos.fill(heads) }?.map { it.art } ?: value
    }
    val mix = now.ref?.takeIf { now.from == From.Mix }?.let { r -> mixes?.firstOrNull { it.id == r } }
    val open = {
        shell.full = false
        nav.go(Key.Queue)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .reveal(shown)
            .clip(RoundedCornerShape(28.dp))
            .background(Kit.c.glass)
            .border(1.dp, Kit.c.line, RoundedCornerShape(28.dp))
            .tap(press = 0.99f, lit = false, onClick = open)
            .padding(horizontal = Space.xl, vertical = Space.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xl),
    ) {
        if (heads.isNotEmpty()) Faces(faces, 44.dp, Kit.c.bg)
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.l)) {
            Column(Modifier.weight(1f, fill = false)) {
                T(stringResource(R.string.next_up), style = Kit.t.sub.copy(fontSize = 15.sp), color = Kit.c.sub)
                val head = mix?.let { title(it) } ?: next.firstOrNull()?.title
                val tail = if (mix != null) count(R.plurals.songs, next.size) else next.firstOrNull()?.by
                Row {
                    head?.let { T(it, Modifier.weight(1f, fill = false), style = Kit.t.strong.copy(fontSize = 16.sp)) }
                    tail?.let { T(" · $it", style = Kit.t.body.copy(fontSize = 16.sp), color = Kit.c.sub) }
                }
            }
            Glyph(Icons.Right, size = 20.dp, tint = Kit.c.sub)
        }
        Action(stringResource(R.string.queue_full), open, icon = Icons.Queue, bg = Kit.c.glass)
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
internal fun face(t: Track): Art? {
    val g = LocalGraph.current
    val art by produceState(t.artists.firstNotNullOfOrNull { it.art }, t.id) {
        value = t.artists.firstOrNull { it.id != null }?.let { a -> soft { g.photos.fill(listOf(a)) }?.firstOrNull()?.art } ?: value
    }
    return art
}

@Composable
internal fun Love(
    t: Track,
    bg: Color = Color.Transparent,
    size: Dp = 40.dp,
) {
    val g = LocalGraph.current
    val liked by remember(t.id) { g.lib.liked(t.id) }.collectAsState(false)
    Btn(if (liked) Icons.Liked else Icons.Heart, {
        g.bg.launch {
            g.lib.like(t, !liked)
            g.tracker.like(t, !liked)
        }
    }, size = size, glyph = size * 0.45f, bg = bg, swap = Swap.Pop)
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
