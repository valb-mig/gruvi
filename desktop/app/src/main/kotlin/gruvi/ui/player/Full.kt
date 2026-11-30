package gruvi.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import gruvi.event.Ctx.From
import gruvi.source.Fmt
import gruvi.track.Track
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.TrackMenu
import gruvi.ui.common.calm
import gruvi.ui.common.label
import gruvi.ui.common.tone
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Chip
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Poster
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.tap
import gruvi.ui.res.R
import gruvi.ui.res.add_to
import gruvi.ui.res.added
import gruvi.ui.res.now_playing
import gruvi.ui.res.source_wait
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun Stage(close: () -> Unit) {
    val g = LocalGraph.current
    val sheets = LocalSheets.current
    val now by g.deck.now.collectAsState()
    Column(
        Modifier
            .fillMaxSize()
            .background(Kit.c.surface)
            .tap(press = 1f) {}
            .padding(horizontal = Space.xxl, vertical = Space.l),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Btn(Icons.Down, close)
            Spacer(Modifier.weight(1f))
            T(stringResource(R.string.now_playing), style = Kit.t.tiny, color = Kit.c.sub)
            Spacer(Modifier.weight(1f))
            Btn(Icons.More, { now.track?.let { t -> sheets.open { TrackMenu(t, From.Other) } } })
        }
        val t = now.track ?: return@Column
        Row(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = Space.xl),
            horizontalArrangement = Arrangement.spacedBy(Space.xxl),
        ) {
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                Box(Modifier.weight(1f, fill = false).aspectRatio(1f, matchHeightConstraintsFirst = true)) {
                    Poster(t.art, round = Radius.l)
                }
                Spacer(Modifier.height(Space.xl))
                Title(t, close)
                Badges(t, close)
            }
            Box(Modifier.weight(1f).fillMaxHeight()) { Words(t) }
        }
    }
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
        })
    }
}

@Composable
internal fun Badges(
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
