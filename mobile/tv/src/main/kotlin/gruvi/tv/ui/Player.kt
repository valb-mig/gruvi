package gruvi.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import gruvi.track.Track
import gruvi.tv.R
import gruvi.tv.ui.kit.Card
import gruvi.tv.ui.kit.Cover
import gruvi.tv.ui.kit.Glyph
import gruvi.tv.ui.kit.Icons
import gruvi.tv.ui.kit.Kit
import gruvi.tv.ui.kit.Note
import gruvi.tv.ui.kit.Shelf
import gruvi.tv.ui.kit.Space
import gruvi.tv.ui.kit.T
import gruvi.tv.ui.kit.clock
import gruvi.tv.ui.kit.deep
import gruvi.tv.ui.kit.tap
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val HOP = 10_000L
private const val BEAT = 500L

@UnstableApi
@Composable
fun Player() {
    val g = LocalGraph.current
    val now by g.deck.now.collectAsState()
    val queue by g.deck.queue.collectAsState()
    val t = now.track
    val ctx = LocalContext.current
    val shade by produceState(Color.Black, t?.art) { value = t?.art?.let { deep(ctx, it) } ?: Color.Black }
    val play = remember { FocusRequester() }
    LaunchedEffect(t != null) { if (t != null) runCatching { play.requestFocus() } }
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(shade, Color.Black)))) {
        if (t == null) {
            Note(Icons.Music, stringResource(R.string.idle), stringResource(R.string.home_empty))
            return@Column
        }
        Row(
            Modifier.weight(1f).fillMaxWidth().padding(start = 48.dp, end = 48.dp, top = 32.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(36.dp),
        ) {
            Cover(t.art, 264.dp, round = 16.dp)
            Column(Modifier.weight(1f)) {
                Head(t)
                Seek(now.len)
                Keys(t, play)
            }
        }
        val rest = queue.drop(now.at + 1).take(30)
        if (rest.isNotEmpty() && !now.shuffle) {
            Shelf(stringResource(R.string.next), Modifier.padding(bottom = Space.m)) {
                itemsIndexed(rest, key = { i, x -> "${now.at + i}${x.id.v}" }) { i, x ->
                    Card(x.art, x.title, x.by, { g.deck.jump(now.at + 1 + i) }, size = 96.dp)
                }
            }
        } else {
            Spacer(Modifier.height(Space.xxl))
        }
    }
}

@UnstableApi
@Composable
private fun Head(t: Track) {
    val g = LocalGraph.current
    val health by g.health.state.collectAsState()
    Box(Modifier.height(22.dp)) { label(health)?.let { T(it, style = Kit.t.sub, color = tone(health)) } }
    T(t.title, style = Kit.t.big, lines = 2)
    T(t.by, Modifier.padding(top = Space.xs), Kit.t.head, Kit.c.text.copy(alpha = 0.75f))
}

@UnstableApi
@Composable
private fun Seek(len: Long) {
    val g = LocalGraph.current
    val src = remember { MutableInteractionSource() }
    val on by src.collectIsFocusedAsState()
    var pos by remember { mutableLongStateOf(g.deck.pos()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            pos = g.deck.pos()
            delay(BEAT)
        }
    }
    val hop = { by: Long ->
        val to = (g.deck.pos() + by).coerceIn(0, (len - 1).coerceAtLeast(0))
        g.deck.seek(to)
        pos = to
        true
    }
    Column(
        Modifier
            .padding(top = Space.l, bottom = Space.s)
            .fillMaxWidth()
            .onKeyEvent { e ->
                when {
                    len <= 0 || e.type != KeyEventType.KeyDown -> false
                    e.key == DirectionLeft -> hop(-HOP)
                    e.key == DirectionRight -> hop(HOP)
                    else -> false
                }
            }.focusable(interactionSource = src),
    ) {
        Box(Modifier.fillMaxWidth().height(12.dp), contentAlignment = Alignment.CenterStart) {
            val h = if (on) 8.dp else 4.dp
            Box(Modifier.fillMaxWidth().height(h).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)))
            val f = if (len > 0) (pos.toFloat() / len).coerceIn(0f, 1f) else 0f
            Box(Modifier.fillMaxWidth(f).height(h).clip(CircleShape).background(Color.White))
        }
        Row(Modifier.fillMaxWidth().padding(top = Space.xs), horizontalArrangement = Arrangement.SpaceBetween) {
            T(clock(pos), style = Kit.t.sub, color = if (on) Kit.c.text else Kit.c.sub)
            T(clock(len), style = Kit.t.sub, color = Kit.c.sub)
        }
    }
}

@UnstableApi
@Composable
private fun Keys(
    t: Track,
    play: FocusRequester,
) {
    val g = LocalGraph.current
    val now by g.deck.now.collectAsState()
    val liked by remember(t.id) { g.lib.liked(t.id) }.collectAsState(false)
    Row(
        Modifier.fillMaxWidth().fillMaxHeight(0.4f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Knob(Icons.PrevFill, g.deck::prev)
        Knob(if (now.playing) Icons.PauseFill else Icons.PlayFill, g.deck::toggle, Modifier.focusRequester(play), 60.dp, main = true)
        Knob(Icons.NextFill, g.deck::next)
        Spacer(Modifier.weight(1f))
        Knob(if (liked) Icons.Liked else Icons.Heart, {
            g.bg.launch {
                g.lib.like(t, !liked)
                g.tracker.like(t, !liked)
            }
        })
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
        modifier.tap(50.dp, 1.08f, onClick).padding(4.dp).size(size).clip(CircleShape).background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(icon, size = size * 0.42f, tint = if (main) Color.Black else Color.White)
    }
}
