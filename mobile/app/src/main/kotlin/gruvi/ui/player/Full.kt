package gruvi.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.event.Ctx.From
import gruvi.show.Cast
import gruvi.show.Show
import gruvi.source.Fmt
import gruvi.track.Track
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.TrackMenu
import gruvi.ui.common.calm
import gruvi.ui.common.label
import gruvi.ui.common.position
import gruvi.ui.common.tone
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Chip
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Fab
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Poster
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Seek
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.clock
import gruvi.ui.kit.tap
import gruvi.util.soft
import kotlinx.coroutines.launch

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

@UnstableApi
@Composable
private fun Body(close: () -> Unit) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val sheets = LocalSheets.current
    val now by g.deck.now.collectAsState()
    var drag by remember { mutableFloatStateOf(0f) }
    var words by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxSize()
            .graphicsLayer { translationY = drag.coerceAtLeast(0f) }
            .background(Kit.c.surface)
            .tap(press = 1f) {}
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (drag > 280f) close()
                        drag = 0f
                    },
                    onDragCancel = { drag = 0f },
                ) { _, dy -> drag += dy }
            }.statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = Space.xl),
    ) {
        Row(Modifier.fillMaxWidth().padding(vertical = Space.s), verticalAlignment = Alignment.CenterVertically) {
            Btn(Icons.Down, close)
            Spacer(Modifier.weight(1f))
            T(stringResource(R.string.now_playing), style = Kit.t.tiny, color = Kit.c.sub)
            Spacer(Modifier.weight(1f))
            Btn(Icons.More, { now.track?.let { t -> sheets.open { TrackMenu(t, From.Other) } } })
        }
        val t = now.track ?: return@Column
        val show = Show.of(t)
        val cast by produceState<Cast?>(null, t.id) { value = if (show) soft { g.scout.of(t) } else null }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = Space.l),
            contentAlignment = Alignment.Center,
        ) {
            if (words && show) {
                Cues(cast)
            } else if (words) {
                Words(t, 26.sp)
            } else {
                Poster(t.art, round = Radius.l, ratio = if (show) 16f / 9f else 1f)
            }
        }
        Title(t, cast?.artists?.takeIf { it.isNotEmpty() }?.joinToString { it.name } ?: t.by, close)
        Badges(t, close)
        val pos by position(g.deck)
        Seek(pos, now.len, g.deck::seek, Modifier.padding(top = Space.m))
        Row(Modifier.fillMaxWidth()) {
            T(clock(pos), style = Kit.t.tiny, color = Kit.c.sub)
            Spacer(Modifier.weight(1f))
            T(clock(now.len), style = Kit.t.tiny, color = Kit.c.sub)
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = Space.l),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Btn(Icons.Shuffle, g.deck::shuffle, tint = if (now.shuffle) Kit.c.text else Kit.c.faint)
            Btn(Icons.PrevFill, g.deck::prev, size = 52.dp, glyph = 28.dp)
            Fab(if (now.playing) Icons.PauseFill else Icons.PlayFill, g.deck::toggle)
            Btn(Icons.NextFill, g.deck::next, size = 52.dp, glyph = 28.dp)
            Btn(
                if (now.repeat == Player.REPEAT_MODE_ONE) Icons.RepeatOne else Icons.Repeat,
                g.deck::repeat,
                tint = if (now.repeat == Player.REPEAT_MODE_OFF) Kit.c.faint else Kit.c.text,
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = Space.m),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Btn(Icons.Mic, { words = !words }, tint = if (words) Kit.c.text else Kit.c.faint)
            Btn(Icons.Queue, {
                close()
                nav.go(Key.Queue)
            }, tint = Kit.c.sub)
            Btn(Icons.Pulse, {
                close()
                nav.go(Key.Diag)
            }, tint = Kit.c.sub)
        }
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
private fun Title(
    t: Track,
    by: String,
    close: () -> Unit,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val liked by remember(t.id) { g.lib.liked(t.id) }.collectAsState(false)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            T(t.title, style = Kit.t.title)
            T(
                by,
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
        })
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
    val sheets = LocalSheets.current
    val live by g.line.playing.collectAsState()
    val health by g.health.state.collectAsState()
    val l = live?.takeIf { it.track.id == t.id }
    val hue =
        when {
            l == null -> Kit.c.sub
            l.src.kind == Track.Kind.Topic && l.stream.fmt.codec == Fmt.Codec.Opus -> Kit.c.ok
            l.src.kind == Track.Kind.Upload -> Kit.c.warn
            else -> Kit.c.text
        }
    val text =
        l?.let { "${label(it.src.kind)} · ${label(it.stream.fmt.codec)} ${it.stream.fmt.kbps}k" } ?: stringResource(R.string.source_wait)
    val now by g.deck.now.collectAsState()
    val lists by remember { g.lib.lists() }.collectAsState(emptyList())
    var added by remember(t.id) { mutableStateOf(false) }
    val target = now.ref?.toLongOrNull()?.takeIf { now.from == From.Smart }?.let { r -> lists.firstOrNull { it.id.v == r } }
    FlowRow(
        Modifier.padding(top = Space.m),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        verticalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Chip(text, icon = Icons.Wave, tone = hue, onClick = { sheets.open { Sources(t) } })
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
