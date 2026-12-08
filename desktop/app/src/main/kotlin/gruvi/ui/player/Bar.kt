package gruvi.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import gruvi.infra.media.Deck
import gruvi.track.Track
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.LocalShell
import gruvi.ui.Side
import gruvi.ui.common.calm
import gruvi.ui.common.label
import gruvi.ui.common.position
import gruvi.ui.common.tone
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Cover
import gruvi.ui.kit.Dot
import gruvi.ui.kit.Fab
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Seek
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.clock
import gruvi.ui.kit.reveal
import gruvi.ui.kit.tap
import gruvi.ui.res.R
import gruvi.ui.res.nothing
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun Bar() {
    val g = LocalGraph.current
    val shell = LocalShell.current
    val now by g.deck.now.collectAsState()
    val hover = remember { MutableInteractionSource() }
    val on by hover.collectIsHoveredAsState()
    val shown = animateFloatAsState(if (on) 1f else 0f, tween(200), label = "shown")
    Row(
        Modifier
            .fillMaxWidth()
            .height(80.dp)
            .hoverable(hover)
            .padding(horizontal = Space.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.weight(1f),
        ) { now.track?.let { Who(it) } ?: T(stringResource(R.string.nothing), style = Kit.t.sub, color = Kit.c.faint) }
        Column(Modifier.widthIn(min = 360.dp, max = 640.dp).weight(1.2f), horizontalAlignment = Alignment.CenterHorizontally) {
            Controls(now, shown)
            Track(now, shown)
        }
        Row(
            Modifier.weight(1.1f),
            horizontalArrangement = Arrangement.spacedBy(Space.xs, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Btn(
                Icons.Pip,
                { shell.mini = !shell.mini },
                Modifier.reveal(shown, shell.mini),
                size = 36.dp,
                glyph = 18.dp,
                tint = if (shell.mini) Kit.c.text else Kit.c.sub,
            )
            Btn(
                Icons.Mic,
                { shell.toggle(Side.Words) },
                size = 36.dp,
                glyph = 18.dp,
                tint =
                if (shell.side ==
                    Side.Words
                ) {
                    Kit.c.text
                } else {
                    Kit.c.sub
                },
            )
            Btn(
                Icons.Queue,
                { shell.toggle(Side.Queue) },
                size = 36.dp,
                glyph = 18.dp,
                tint =
                if (shell.side ==
                    Side.Queue
                ) {
                    Kit.c.text
                } else {
                    Kit.c.sub
                },
            )
            Volume(now.volume)
        }
    }
}

@Composable
private fun Who(t: Track) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val shell = LocalShell.current
    val health by g.health.state.collectAsState()
    val liked by remember(t.id) { g.lib.liked(t.id) }.collectAsState(false)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        Box(Modifier.tap(press = 0.97f) { shell.full = !shell.full }) { Cover(t.art, 52.dp) }
        Column(Modifier.weight(1f, fill = false)) {
            T(t.title, style = Kit.t.strong)
            if (calm(health)) {
                T(
                    t.by,
                    Modifier.tap {
                        t.artists.firstOrNull { it.id != null }?.let {
                            shell.full = false
                            nav.go(Key.Artist(it.id!!.v, it.name))
                        }
                    },
                    style = Kit.t.sub,
                    color = Kit.c.sub,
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
        Btn(if (liked) Icons.Liked else Icons.Heart, {
            g.bg.launch {
                g.lib.like(t, !liked)
                g.tracker.like(t, !liked)
            }
        }, size = 36.dp, glyph = 18.dp, tint = if (liked) Kit.c.text else Kit.c.sub)
    }
}

@Composable
private fun Controls(
    now: Deck.Now,
    shown: State<Float>,
) {
    val g = LocalGraph.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        Btn(
            Icons.Shuffle,
            g.deck::shuffle,
            Modifier.reveal(shown, now.shuffle),
            size = 36.dp,
            glyph = 18.dp,
            tint = if (now.shuffle) Kit.c.text else Kit.c.faint,
        )
        Btn(Icons.PrevFill, g.deck::prev, size = 40.dp, glyph = 20.dp)
        Fab(if (now.playing) Icons.PauseFill else Icons.PlayFill, g.deck::toggle, size = 44.dp)
        Btn(Icons.NextFill, g.deck::next, size = 40.dp, glyph = 20.dp)
        Btn(
            if (now.repeat == Deck.ONE) Icons.RepeatOne else Icons.Repeat,
            g.deck::repeat,
            Modifier.reveal(shown, now.repeat != Deck.OFF),
            size = 36.dp,
            glyph = 18.dp,
            tint = if (now.repeat == Deck.OFF) Kit.c.faint else Kit.c.text,
        )
    }
}

@Composable
private fun Track(
    now: Deck.Now,
    shown: State<Float>,
) {
    val g = LocalGraph.current
    val pos by position(g.deck)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        T(clock(pos), Modifier.width(44.dp).reveal(shown, false), style = Kit.t.tiny, color = Kit.c.sub)
        Seek(pos, now.len, g.deck::seek, Modifier.weight(1f))
        T(clock(now.len), Modifier.width(44.dp).reveal(shown, false), style = Kit.t.tiny, color = Kit.c.sub)
    }
}

@Composable
private fun Volume(v: Int) {
    val g = LocalGraph.current
    Btn(if (v == 0) Icons.Mute else Icons.Volume, { g.deck.volume(if (v == 0) 60 else 0) }, size = 36.dp, glyph = 18.dp, tint = Kit.c.sub)
    Seek(v.toLong(), 100, { g.deck.volume(it.toInt()) }, Modifier.width(80.dp))
}
