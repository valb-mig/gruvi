package gruvi.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.event.Ctx.From
import gruvi.infra.media.Deck
import gruvi.show.Cast
import gruvi.show.Show
import gruvi.track.Track
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.TrackMenu
import gruvi.ui.common.calm
import gruvi.ui.common.label
import gruvi.ui.common.position
import gruvi.ui.common.tone
import gruvi.ui.kit.Action
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Chip
import gruvi.ui.kit.Cover
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Fab
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Haze
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Option
import gruvi.ui.kit.Poster
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Seek
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.clock
import gruvi.ui.kit.tap
import gruvi.ui.kit.veil
import gruvi.ui.mix.title
import gruvi.util.soft
import kotlinx.coroutines.launch

private val BAR = 56.dp
private val HEAD = BAR + 96.dp
private val DOCK = 250.dp

@UnstableApi
@Composable
fun Full(
    open: Boolean,
    close: () -> Unit,
) {
    AnimatedVisibility(
        open,
        enter = slideInVertically(tween(260)) { it },
        exit = slideOutVertically(tween(200)) { it },
    ) {
        Body(close)
    }
}

private class Pull(
    private val close: () -> Unit,
) : NestedScrollConnection {
    var drag by mutableFloatStateOf(0f)

    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        if (drag <= 0f || available.y >= 0f) return Offset.Zero
        val d = maxOf(available.y, -drag)
        drag += d
        return Offset(0f, d)
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
        drag += available.y
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (drag <= 0f) return Velocity.Zero
        if (drag > 280f || available.y > 2_400f) {
            close()
        } else {
            animate(drag, 0f, animationSpec = tween(180)) { v, _ -> drag = v }
        }
        drag = 0f
        return available
    }
}

@UnstableApi
@Composable
private fun Body(close: () -> Unit) {
    val g = LocalGraph.current
    val now by g.deck.now.collectAsState()
    val pull = remember(close) { Pull(close) }
    val t = now.track
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { translationY = pull.drag }
            .tap(press = 1f) {}
            .nestedScroll(pull),
    ) {
        Haze(t?.art)
        if (t != null) Stage(t, now, close)
        Bar(t, close)
    }
}

@UnstableApi
@Composable
private fun Bar(
    t: Track?,
    close: () -> Unit,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val sheets = LocalSheets.current
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(BAR)
            .padding(horizontal = Space.xl),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Action(stringResource(R.string.close), close, icon = Icons.Down, bg = veil)
        Spacer(Modifier.weight(1f))
        if (t != null) {
            Btn(Icons.More, {
                sheets.open {
                    TrackMenu(t, From.Other) {
                        Option(Icons.Wave, stringResource(R.string.source_title), { sheets.open { Sources(t) } })
                        Option(Icons.Pulse, stringResource(R.string.diag), {
                            sheets.close()
                            close()
                            nav.go(Key.Diag)
                        })
                    }
                }
            }, bg = veil)
        }
    }
}

@UnstableApi
@Composable
private fun BoxScope.Stage(
    t: Track,
    now: Deck.Now,
    close: () -> Unit,
) {
    val g = LocalGraph.current
    val list = rememberLazyListState()
    val density = LocalDensity.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val head = top + HEAD
    val dock = bottom + DOCK
    val show = Show.of(t)
    val cast by produceState<Cast?>(null, t.id) { value = if (show) soft { g.scout.of(t) } else null }
    val by = cast?.artists?.takeIf { it.isNotEmpty() }?.joinToString { it.name } ?: t.by
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val words = maxHeight - head - dock
        val target = maxHeight - dock
        val ratio = maxWidth / target
        val headPx = with(density) { head.roundToPx() }
        val reach = with(density) { (target - head).toPx() }.coerceAtLeast(1f)
        val p by remember(reach) {
            derivedStateOf {
                val s = if (list.firstVisibleItemIndex > 0) reach else list.firstVisibleItemScrollOffset.toFloat()
                ((s / reach - 0.45f) / 0.4f).coerceIn(0f, 1f)
            }
        }
        val compact by remember { derivedStateOf { p > 0.01f } }
        LaunchedEffect(list, headPx, reach) {
            snapshotFlow { list.isScrollInProgress }.collect { moving ->
                if (moving || list.firstVisibleItemIndex > 0) return@collect
                val s = list.firstVisibleItemScrollOffset
                if (s == 0 || s >= reach - 1) return@collect
                if (s > reach * 0.4f) list.animateScrollToItem(2, -headPx) else list.animateScrollToItem(0)
            }
        }
        LazyColumn(Modifier.fillMaxSize(), list, contentPadding = PaddingValues(bottom = dock)) {
            item("art") {
                Box(Modifier.fillMaxWidth().height(target)) {
                    Poster(t.art, Modifier.fade(), round = 0.dp, ratio = ratio)
                    Info(t, by, close, Modifier.align(Alignment.BottomStart).padding(bottom = Space.s).graphicsLayer { alpha = 1f - p })
                }
            }
            item("words") {
                Box(Modifier.fillMaxWidth().height(words).padding(horizontal = Space.xl).graphicsLayer { alpha = p }) {
                    if (show) Cues(cast) else Words(t, 25.sp)
                }
            }
        }
        if (compact) Head(t, by, top, Modifier.graphicsLayer { alpha = p })
        Dock(now, close, Modifier.align(Alignment.BottomCenter))
    }
}

private fun Modifier.fade(): Modifier =
    graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent {
        drawContent()
        drawRect(Brush.verticalGradient(0.5f to Color.Black, 0.94f to Color.Transparent), blendMode = BlendMode.DstIn)
    }

private val big
    @Composable get() = Kit.t.big.copy(fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.9).sp)

@UnstableApi
@Composable
private fun Info(
    t: Track,
    by: String,
    close: () -> Unit,
    modifier: Modifier,
) {
    Column(modifier.padding(horizontal = Space.xl), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            T(t.title, Modifier.weight(1f), style = big, lines = 2)
            Love(t)
        }
        Artist(t, by, 28.dp, close)
        Facts(t, close)
        Badges(t, close)
    }
}

@UnstableApi
@Composable
private fun Head(
    t: Track,
    by: String,
    top: Dp,
    modifier: Modifier,
) {
    val bg = Kit.c.bg
    Row(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0.74f to bg, 1f to Color.Transparent))
            .padding(start = Space.xl, end = Space.xl, top = top + BAR + Space.s, bottom = Space.xl),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Cover(t.art, 64.dp, round = Radius.m)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            T(t.title, style = Kit.t.big.copy(fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold))
            T(by, style = Kit.t.sub, color = Kit.c.sub)
        }
        Love(t)
    }
}

@UnstableApi
@Composable
private fun Artist(
    t: Track,
    by: String,
    size: Dp,
    close: () -> Unit,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val artist = t.artists.firstOrNull { it.id != null }
    val face by produceState(t.artists.firstNotNullOfOrNull { it.art }, t.id) {
        value = artist?.let { a -> soft { g.photos.fill(listOf(a)) }?.firstOrNull()?.art } ?: value
    }
    Row(
        artist?.let { a ->
            Modifier.tap {
                close()
                nav.go(Key.Artist(a.id!!.v, a.name))
            }
        } ?: Modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Cover(face, size, circle = true)
        T(by, style = Kit.t.head.copy(fontSize = 17.sp), color = Kit.c.sub)
    }
}

@UnstableApi
@Composable
private fun Facts(
    t: Track,
    close: () -> Unit,
) {
    val nav = LocalNav.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        t.ms?.let { Fact(Icons.Clock, clock(it)) }
        t.album?.let { a ->
            if (t.ms != null) T("•", style = Kit.t.sub, color = Kit.c.faint)
            Fact(
                Icons.Disc,
                a.title,
                a.id?.let { id ->
                    {
                        close()
                        nav.go(Key.Album(id.v, a.title))
                    }
                },
            )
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
        onClick?.let { Modifier.tap(onClick = it) } ?: Modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Glyph(icon, size = 15.dp, tint = Kit.c.sub)
        T(text, style = Kit.t.sub, color = Kit.c.sub)
    }
}

@UnstableApi
@Composable
private fun Love(t: Track) {
    val g = LocalGraph.current
    val liked by remember(t.id) { g.lib.liked(t.id) }.collectAsState(false)
    Btn(if (liked) Icons.Liked else Icons.Heart, {
        g.bg.launch {
            g.lib.like(t, !liked)
            g.tracker.like(t, !liked)
        }
    }, bg = veil)
}

@UnstableApi
@Composable
private fun Dock(
    now: Deck.Now,
    close: () -> Unit,
    modifier: Modifier,
) {
    val g = LocalGraph.current
    val bg = Kit.c.bg
    val pos by position(g.deck)
    Column(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to Color.Transparent, 0.28f to bg))
            .navigationBarsPadding()
            .padding(start = Space.xl, end = Space.xl, top = BAR, bottom = Space.l),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Seek(pos, now.len, g.deck::seek)
            Row(Modifier.fillMaxWidth()) {
                T(clock(pos), style = Kit.t.tiny, color = Kit.c.sub)
                Spacer(Modifier.weight(1f))
                T(clock(now.len), style = Kit.t.tiny, color = Kit.c.sub)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Btn(Icons.Shuffle, g.deck::shuffle, tint = if (now.shuffle) Kit.c.text else Kit.c.sub)
            Btn(Icons.PrevFill, g.deck::prev, size = 52.dp, glyph = 28.dp)
            Fab(if (now.playing) Icons.PauseFill else Icons.PlayFill, g.deck::toggle, size = 76.dp)
            Btn(Icons.NextFill, g.deck::next, size = 52.dp, glyph = 28.dp)
            Btn(
                if (now.repeat == Player.REPEAT_MODE_ONE) Icons.RepeatOne else Icons.Repeat,
                g.deck::repeat,
                tint = if (now.repeat == Player.REPEAT_MODE_OFF) Kit.c.sub else Kit.c.text,
            )
        }
        Next(now, close)
    }
}

@UnstableApi
@Composable
private fun Next(
    now: Deck.Now,
    close: () -> Unit,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val queue by g.deck.queue.collectAsState()
    val mixes by remember { g.mixes.mixes() }.collectAsState(null)
    val n = queue.getOrNull(now.at + 1) ?: return
    val mix = now.ref?.takeIf { now.from == From.Mix }?.let { r -> mixes?.firstOrNull { it.id == r } }
    val shape = RoundedCornerShape(Radius.xl)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(veil)
            .border(1.dp, Kit.c.line, shape)
            .tap(press = 0.99f) {
                close()
                nav.go(Key.Queue)
            }
            .padding(Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Cover(n.art, 44.dp)
        Column(Modifier.weight(1f)) {
            val label = stringResource(R.string.up_next)
            T(mix?.let { "$label · ${title(it)}" } ?: label, style = Kit.t.tiny, color = Kit.c.sub)
            Row {
                T(n.title, Modifier.weight(1f, fill = false), style = Kit.t.strong)
                T(" · ${n.by}", style = Kit.t.body, color = Kit.c.sub)
            }
        }
        Glyph(Icons.Queue, size = 20.dp)
    }
}

@UnstableApi
@Composable
private fun Cues(c: Cast?) {
    val g = LocalGraph.current
    val cues = c?.cues.orEmpty()
    if (cues.isEmpty()) return Empty(Icons.Mic, stringResource(R.string.no_setlist), stringResource(R.string.no_setlist_sub))
    val pos by position(g.deck, 1_000)
    val on = cues.indexOfLast { (it.at ?: Long.MAX_VALUE) <= pos }
    LazyColumn(Modifier.fillMaxSize()) {
        itemsIndexed(cues) { i, cue ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .then(cue.at?.let { ms -> Modifier.tap(press = 0.98f) { g.deck.seek(ms) } } ?: Modifier)
                    .padding(vertical = Space.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.m),
            ) {
                T(cue.at?.let(::clock) ?: "${i + 1}", Modifier.width(56.dp), style = Kit.t.sub, color = Kit.c.sub)
                T(cue.title, style = Kit.t.head, color = if (i == on) Kit.c.text else Kit.c.sub, lines = 2)
            }
        }
    }
}

@UnstableApi
@Composable
private fun Badges(
    t: Track,
    close: () -> Unit,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val health by g.health.state.collectAsState()
    val now by g.deck.now.collectAsState()
    val lists by remember { g.lib.lists() }.collectAsState(emptyList())
    var added by remember(t.id) { mutableStateOf(false) }
    val target = now.ref?.toLongOrNull()?.takeIf { now.from == From.Smart }?.let { r -> lists.firstOrNull { it.id.v == r } }
    if (target == null && calm(health)) return
    FlowRow(
        Modifier.padding(top = Space.xs),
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
