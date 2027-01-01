package gruvi.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key.Companion.DirectionLeft
import androidx.compose.ui.input.key.Key.Companion.DirectionRight
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import gruvi.infra.media.Deck
import gruvi.lyric.Lyric
import gruvi.track.Track
import gruvi.tv.R
import gruvi.tv.ui.kit.Cover
import gruvi.tv.ui.kit.Glyph
import gruvi.tv.ui.kit.Icons
import gruvi.tv.ui.kit.Kit
import gruvi.tv.ui.kit.Line
import gruvi.tv.ui.kit.Note
import gruvi.tv.ui.kit.Radius
import gruvi.tv.ui.kit.Space
import gruvi.tv.ui.kit.T
import gruvi.tv.ui.kit.clock
import gruvi.tv.ui.kit.deep
import gruvi.tv.ui.kit.tap
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

const val HOP = 10_000L
private const val BEAT = 500L

private enum class Side(
    val label: Int,
) {
    Words(R.string.words),
    About(R.string.about),
    Queue(R.string.queue),
}

@UnstableApi
@Composable
fun Player() {
    val g = LocalGraph.current
    val now by g.deck.now.collectAsState()
    val t = now.track
    val ctx = LocalContext.current
    val shade by produceState(Color.Black, t?.art) { value = t?.art?.let { deep(ctx, it) } ?: Color.Black }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(shade, Color.Black)))) {
        if (t == null) Note(Icons.Music, stringResource(R.string.idle), stringResource(R.string.home_empty)) else Stage(t, now)
    }
}

@UnstableApi
@Composable
private fun Stage(
    t: Track,
    now: Deck.Now,
) {
    val g = LocalGraph.current
    val play = remember { FocusRequester() }
    val panel = remember { FocusRequester() }
    val tab = remember { FocusRequester() }
    var side by rememberSaveable { mutableStateOf(Side.Words) }
    var full by rememberSaveable { mutableStateOf(false) }
    var back by remember { mutableStateOf(false) }
    val lyric = load(t.id.v) { g.lyrics.of(t) }
    val reading = (lyric as? Load.Done)?.v?.let { it != Lyric.None } == true && (full || side == Side.Words)
    Awake(now.playing && reading)
    BackHandler(full) {
        full = false
        back = true
    }
    if (full) return Karaoke(t, now, lyric)
    LaunchedEffect(Unit) {
        runCatching { (if (back) panel else play).requestFocus() }
        back = false
    }
    Row(
        Modifier.fillMaxSize().padding(start = 48.dp, end = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(36.dp),
    ) {
        Column(Modifier.width(360.dp).fillMaxHeight().padding(vertical = 27.dp), verticalArrangement = Arrangement.Center) {
            Cover(t.art, 216.dp, round = 16.dp)
            Head(t)
            Seek(now.len)
            Keys(t, now, play)
        }
        Column(Modifier.weight(1f).fillMaxHeight().padding(top = 27.dp)) {
            Row(
                Modifier.padding(bottom = Space.s).focusProperties { onEnter = { tab.requestFocus() } }.focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(Space.xs),
            ) {
                Side.entries.forEach { s ->
                    Tab(stringResource(s.label), s == side, if (s == side) Modifier.focusRequester(tab) else Modifier) { side = s }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (side) {
                    Side.Words ->
                        Box(
                            Modifier
                                .fillMaxSize()
                                .padding(bottom = 27.dp)
                                .focusRequester(panel)
                                .tap(Radius.xl, 1f) { if (reading) full = true }
                                .padding(horizontal = Space.l),
                        ) { Words(lyric, 25.sp) }
                    Side.About -> key(t.id) { About(t) }
                    Side.Queue -> Queue(now)
                }
            }
        }
    }
}

@Composable
private fun Awake(on: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, on) {
        view.keepScreenOn = on
        onDispose { view.keepScreenOn = false }
    }
}

@Composable
private fun Tab(
    name: String,
    on: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .tap(50.dp, onClick = onClick)
            .padding(3.dp)
            .clip(CircleShape)
            .background(if (on) Color.White.copy(alpha = 0.2f) else Color.Transparent)
            .padding(horizontal = Space.l, vertical = 7.dp),
    ) {
        T(name, style = Kit.t.strong, color = if (on) Kit.c.text else Kit.c.text.copy(alpha = 0.6f))
    }
}

@UnstableApi
@Composable
private fun Queue(now: Deck.Now) {
    val g = LocalGraph.current
    val menu = LocalMenu.current
    val queue by g.deck.queue.collectAsState()
    val list = rememberLazyListState(now.at.coerceAtLeast(0))
    LazyColumn(
        Modifier.fillMaxSize().focusRestorer(),
        list,
        contentPadding = PaddingValues(top = Space.xs, bottom = Space.xxl),
    ) {
        itemsIndexed(queue, key = { i, x -> "$i${x.id.v}" }) { i, x ->
            Line(x, i + 1, i == now.at, { g.deck.jump(i) }, onHold = { menu(x) })
        }
    }
}

@UnstableApi
@Composable
private fun Head(t: Track) {
    val g = LocalGraph.current
    val health by g.health.state.collectAsState()
    Box(Modifier.padding(top = Space.s).height(20.dp)) { label(health)?.let { T(it, style = Kit.t.sub, color = tone(health)) } }
    T(t.title, style = Kit.t.title, lines = 2)
    T(t.by, Modifier.padding(top = 2.dp), Kit.t.body, Kit.c.text.copy(alpha = 0.75f))
    t.album?.let { T(it.title, style = Kit.t.sub, color = Kit.c.text.copy(alpha = 0.5f)) }
}

@UnstableApi
@Composable
fun position(d: Deck): State<Long> =
    produceState(d.pos(), d) {
        while (isActive) {
            value = d.pos()
            delay(BEAT)
        }
    }

@UnstableApi
fun Deck.hop(
    by: Long,
    len: Long,
) {
    if (len > 0) seek((pos() + by).coerceIn(0, len - 1))
}

@Composable
fun Bar(
    pos: State<Long>,
    len: Long,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier.fillMaxWidth().height(size).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)).drawBehind {
            val f = if (len > 0) (pos.value.toFloat() / len).coerceIn(0f, 1f) else 0f
            drawRoundRect(Color.White, size = this.size.copy(width = this.size.width * f), cornerRadius = CornerRadius(this.size.height))
        },
    )
}

@UnstableApi
@Composable
private fun Seek(len: Long) {
    val g = LocalGraph.current
    val src = remember { MutableInteractionSource() }
    val on by src.collectIsFocusedAsState()
    val pos = position(g.deck)
    Column(
        Modifier
            .padding(top = Space.m, bottom = Space.s)
            .fillMaxWidth()
            .onKeyEvent { e ->
                when {
                    len <= 0 || e.type != KeyEventType.KeyDown -> false
                    e.key == DirectionLeft -> true.also { g.deck.hop(-HOP, len) }
                    e.key == DirectionRight -> true.also { g.deck.hop(HOP, len) }
                    else -> false
                }
            }.focusable(interactionSource = src),
    ) {
        Box(Modifier.fillMaxWidth().height(12.dp), contentAlignment = Alignment.CenterStart) { Bar(pos, len, if (on) 8.dp else 4.dp) }
        Row(Modifier.fillMaxWidth().padding(top = Space.xs), horizontalArrangement = Arrangement.SpaceBetween) {
            T(clock(pos.value), style = Kit.t.sub, color = if (on) Kit.c.text else Kit.c.sub)
            T(clock(len), style = Kit.t.sub, color = Kit.c.sub)
        }
    }
}

@UnstableApi
@Composable
private fun Keys(
    t: Track,
    now: Deck.Now,
    play: FocusRequester,
) {
    val g = LocalGraph.current
    val liked by remember(t.id) { g.lib.liked(t.id) }.collectAsState(false)
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Knob(Icons.PrevFill, g.deck::prev)
        Knob(if (now.playing) Icons.PauseFill else Icons.PlayFill, g.deck::toggle, Modifier.focusRequester(play), 56.dp, main = true)
        Knob(Icons.NextFill, g.deck::next)
        Knob(if (liked) Icons.Liked else Icons.Heart, { g.love(t, !liked) })
        Knob(Icons.Shuffle, g.deck::shuffle, on = now.shuffle)
        Knob(
            if (now.repeat == Player.REPEAT_MODE_ONE) Icons.RepeatOne else Icons.Repeat,
            g.deck::repeat,
            on = now.repeat != Player.REPEAT_MODE_OFF,
        )
    }
}

@Composable
private fun Knob(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    main: Boolean = false,
    on: Boolean = false,
) {
    val bg =
        when {
            main -> Color.White
            on -> Color.White.copy(alpha = 0.28f)
            else -> Color.White.copy(alpha = 0.1f)
        }
    Box(
        modifier.tap(50.dp, 1.08f, onClick = onClick).padding(4.dp).size(size).clip(CircleShape).background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(icon, size = size * 0.42f, tint = if (main) Color.Black else Color.White)
    }
}
