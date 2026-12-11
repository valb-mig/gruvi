package gruvi.ui.home

import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gruvi.event.Ctx.From
import gruvi.mix.Mix
import gruvi.track.covers
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.kit.Block
import gruvi.ui.kit.Clear
import gruvi.ui.kit.Discs
import gruvi.ui.kit.Fab
import gruvi.ui.kit.Halo
import gruvi.ui.kit.Header
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Slate
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.reveal
import gruvi.ui.kit.shown
import gruvi.ui.mix.Mark
import gruvi.ui.mix.stats
import gruvi.ui.mix.title
import gruvi.ui.res.R
import gruvi.ui.res.made
import org.jetbrains.compose.resources.stringResource

private val Mix.arts get() = tracks.covers(3)

private val name
    @Composable get() = Kit.t.strong.copy(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)

private val small
    @Composable get() = Kit.t.sub.copy(fontSize = 13.sp, lineHeight = 18.sp)

@Composable
fun Bento(made: List<Mix>) {
    val nav = LocalNav.current
    val (daily, rest) = made.partition { it.kind == Mix.Kind.Daily }
    val (news, back) = rest.partition { it.kind == Mix.Kind.Weekly || it.kind == Mix.Kind.Fresh }
    val top = daily.take(3) + news
    val row = daily.drop(3) + back
    Column {
        Header(stringResource(R.string.made), onMore = { nav.go(Key.Taste) })
        Column(Modifier.padding(horizontal = Space.l), verticalArrangement = Arrangement.spacedBy(Space.l)) {
            top.firstOrNull()?.let { m ->
                Row(Modifier.fillMaxWidth().height(368.dp), horizontalArrangement = Arrangement.spacedBy(Space.l)) {
                    Big(m, Modifier.weight(2f).fillMaxHeight())
                    top.drop(1).chunked(2).forEach { col ->
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Space.l)) {
                            col.forEach { Cell(it, Modifier.weight(1f).fillMaxWidth()) }
                        }
                    }
                }
            }
            row.chunked(3).forEach { line ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                    line.forEach { Pill(it, Modifier.weight(1f)) }
                    repeat(3 - line.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun Big(
    m: Mix,
    modifier: Modifier,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    Block({ nav.go(Key.Mix(m.id)) }, modifier, back = { Halo(m.arts, false, Modifier.matchParentSize()) }) {
        Mark(m, Modifier.align(Alignment.TopEnd).padding(Space.xl).width(168.dp))
        Column(
            Modifier.align(Alignment.BottomStart).fillMaxWidth(0.7f).padding(Space.xl),
            verticalArrangement = Arrangement.spacedBy(Space.xs),
        ) {
            T(title(m), style = huge)
            T(stats(m), style = Kit.t.body.copy(fontSize = 15.sp), color = Kit.c.sub)
            Discs(m.arts, 128.dp, Modifier.padding(top = Space.l), stack = true)
        }
        Fab(Icons.PlayFill, { g.deck.play(m.tracks, 0, From.Mix) }, Modifier.align(Alignment.BottomEnd).padding(Space.xl), size = 48.dp)
    }
}

@Composable
private fun Cell(
    m: Mix,
    modifier: Modifier,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val aura = m.kind == Mix.Kind.Daily
    val src = remember { MutableInteractionSource() }
    val shown = src.shown()
    Block(
        { nav.go(Key.Mix(m.id)) },
        modifier.hoverable(src),
        back = { if (aura) Halo(m.arts, false, Modifier.matchParentSize()) else Slate() },
    ) {
        Column(Modifier.fillMaxSize().padding(Space.l), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                Mark(m, Modifier.width(40.dp))
                Column {
                    T(title(m), style = name, lines = 2)
                    T(stats(m), style = small, color = Kit.c.sub)
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Discs(m.arts, 56.dp, Modifier.weight(1f))
                Fab(Icons.PlayFill, { g.deck.play(m.tracks, 0, From.Mix) }, Modifier.reveal(shown), size = 36.dp)
            }
        }
    }
}

@Composable
private fun Pill(
    m: Mix,
    modifier: Modifier,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    Block({ nav.go(Key.Mix(m.id)) }, modifier, back = { Clear() }) {
        Row(
            Modifier.padding(start = Space.s, end = Space.l, top = Space.s, bottom = Space.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Mark(m, Modifier.width(52.dp))
            Column(Modifier.weight(1f)) {
                T(title(m), style = name)
                T(stats(m), style = small, color = Kit.c.sub)
            }
            Fab(Icons.PlayFill, { g.deck.play(m.tracks, 0, From.Mix) }, size = 36.dp)
        }
    }
}
