package gruvi.tv.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key.Companion.DirectionCenter
import androidx.compose.ui.input.key.Key.Companion.DirectionDown
import androidx.compose.ui.input.key.Key.Companion.DirectionLeft
import androidx.compose.ui.input.key.Key.Companion.DirectionRight
import androidx.compose.ui.input.key.Key.Companion.DirectionUp
import androidx.compose.ui.input.key.Key.Companion.Enter
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import gruvi.infra.media.Deck
import gruvi.lyric.Lyric
import gruvi.track.Track
import gruvi.tv.R
import gruvi.tv.ui.kit.Busy
import gruvi.tv.ui.kit.Cover
import gruvi.tv.ui.kit.Glyph
import gruvi.tv.ui.kit.Icons
import gruvi.tv.ui.kit.Kit
import gruvi.tv.ui.kit.Note
import gruvi.tv.ui.kit.Space
import gruvi.tv.ui.kit.T
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val TICK = 150L
private const val LEAD = 200L
private const val TIPS = 7_000L

@UnstableApi
@Composable
fun Words(
    s: Load<Lyric>,
    size: TextUnit,
    roll: ScrollState = rememberScrollState(),
) {
    when (s) {
        Load.Wait -> Busy()
        Load.Fail -> Blank()
        is Load.Done ->
            when (val l = s.v) {
                is Lyric.Synced -> key(l) { Verses(l, size) }
                is Lyric.Plain ->
                    Column(Modifier.fillMaxSize().fade().verticalScroll(roll, enabled = false).padding(vertical = 56.dp)) {
                        T(l.text, style = verse(size * 0.8f), color = Kit.c.text.copy(alpha = 0.8f), lines = Int.MAX_VALUE)
                    }
                Lyric.None -> Blank()
            }
    }
}

@Composable
private fun Blank() = Note(Icons.Mic, stringResource(R.string.no_lyrics), stringResource(R.string.no_lyrics_sub))

@UnstableApi
@Composable
private fun Verses(
    l: Lyric.Synced,
    size: TextUnit,
) {
    val g = LocalGraph.current
    val at by produceState(l.at(g.deck.pos() + LEAD), l) {
        while (isActive) {
            value = l.at(g.deck.pos() + LEAD)
            delay(TICK)
        }
    }
    val list = rememberLazyListState(at.coerceAtLeast(0))
    LaunchedEffect(at) { list.animateScrollToItem(at.coerceAtLeast(0)) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().fade(),
            state = list,
            contentPadding = PaddingValues(top = maxHeight * 0.34f, bottom = maxHeight * 0.6f),
            userScrollEnabled = false,
        ) {
            itemsIndexed(l.lines) { i, line -> Verse(line.text, i - at, size) }
        }
    }
}

@Composable
private fun Verse(
    text: String,
    gap: Int,
    size: TextUnit,
) {
    val alpha =
        animateFloatAsState(
            when {
                gap == 0 -> 1f
                abs(gap) == 1 -> 0.45f
                else -> 0.28f
            },
            tween(300),
            label = "alpha",
        )
    T(
        text.ifBlank { "♪" },
        Modifier.fillMaxWidth().padding(vertical = size.value.dp * 0.32f).graphicsLayer { this.alpha = alpha.value },
        verse(size),
        lines = 4,
    )
}

@Composable
private fun verse(size: TextUnit) =
    Kit.t.big.copy(fontSize = size, lineHeight = size * 1.25f, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp)

private fun Modifier.fade(): Modifier =
    graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent {
        drawContent()
        drawRect(
            Brush.verticalGradient(0f to Color.Transparent, 0.16f to Color.Black, 0.8f to Color.Black, 1f to Color.Transparent),
            blendMode = BlendMode.DstIn,
        )
    }

private fun Deck.step(
    l: Lyric.Synced,
    by: Int,
) {
    val at = l.at(pos() + LEAD)
    val to = generateSequence(at + by) { it + by }.takeWhile { it in l.lines.indices }.firstOrNull { l.lines[it].text.isNotBlank() }
    seek(to?.let { l.lines[it].at } ?: if (by < 0) 0 else return)
}

@UnstableApi
@Composable
fun Karaoke(
    t: Track,
    now: Deck.Now,
    s: Load<Lyric>,
) {
    val g = LocalGraph.current
    val scope = rememberCoroutineScope()
    val roll = rememberScrollState()
    val spot = remember { FocusRequester() }
    var tips by remember { mutableStateOf(true) }
    val lyric = (s as? Load.Done)?.v
    val move = { by: Int ->
        when (lyric) {
            is Lyric.Synced -> g.deck.step(lyric, by)
            is Lyric.Plain -> scope.launch { roll.animateScrollBy(by * roll.viewportSize * 0.4f) }
            else -> Unit
        }
    }
    LaunchedEffect(Unit) {
        runCatching { spot.requestFocus() }
        delay(TIPS)
        tips = false
    }
    LaunchedEffect(t.id) { roll.scrollTo(0) }
    Column(
        Modifier
            .fillMaxSize()
            .onKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (e.key) {
                    DirectionUp -> move(-1)
                    DirectionDown -> move(1)
                    DirectionLeft -> g.deck.hop(-HOP, now.len)
                    DirectionRight -> g.deck.hop(HOP, now.len)
                    DirectionCenter, Enter -> if (e.nativeKeyEvent.repeatCount == 0) g.deck.toggle()
                    else -> return@onKeyEvent false
                }
                true
            }.focusRequester(spot)
            .focusable()
            .padding(horizontal = 64.dp),
    ) {
        Box(Modifier.weight(1f).fillMaxWidth()) { Words(s, 36.sp, roll) }
        Row(
            Modifier.fillMaxWidth().height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Cover(t.art, 44.dp)
            Column(Modifier.weight(1f)) {
                T(t.title, style = Kit.t.strong)
                T(t.by, style = Kit.t.sub, color = Kit.c.sub)
            }
            if (!now.playing) Glyph(Icons.PauseFill, size = 18.dp)
            if (tips || !now.playing) {
                val tip = if (lyric is Lyric.Plain) R.string.tips_plain else R.string.tips
                T(stringResource(tip), style = Kit.t.sub, color = Kit.c.sub)
            }
        }
        Bar(position(g.deck), now.len, 3.dp, Modifier.padding(top = Space.s, bottom = 27.dp))
    }
}
