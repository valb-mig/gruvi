package gruvi.ui.home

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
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
import gruvi.ui.mix.Mark
import gruvi.ui.mix.stats
import gruvi.ui.mix.title

private const val CELL = 148

private val Mix.arts get() = tracks.covers(3)

private val name
    @Composable get() = Kit.t.head.copy(fontWeight = FontWeight.Bold)

@UnstableApi
@Composable
fun Bento(made: List<Mix>) {
    val nav = LocalNav.current
    val (daily, rest) = made.partition { it.kind == Mix.Kind.Daily }
    val (news, back) = rest.partition { it.kind == Mix.Kind.Weekly || it.kind == Mix.Kind.Fresh }
    val top = daily.take(3) + news
    val cells = top.drop(1)
    Column {
        Header(stringResource(R.string.made), stringResource(R.string.made_sub), Icons.Wave, { nav.go(Key.Taste) })
        Column(Modifier.fillMaxWidth().padding(horizontal = Space.l), verticalArrangement = Arrangement.spacedBy(Space.m)) {
            top.firstOrNull()?.let { Big(it) }
            if (cells.isNotEmpty()) {
                val n = minOf(2, cells.size)
                Row(
                    Modifier.fillMaxWidth().height((CELL * n).dp + Space.m * (n - 1)),
                    horizontalArrangement = Arrangement.spacedBy(Space.m),
                ) {
                    cells.chunked(2).forEach { col ->
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Space.m)) {
                            col.forEach { Cell(it, Modifier.weight(1f).fillMaxWidth()) }
                        }
                    }
                }
            }
            (daily.drop(3) + back).forEach { Pill(it) }
        }
    }
}

@UnstableApi
@Composable
private fun Big(m: Mix) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    Block(
        { nav.go(Key.Mix(m.id)) },
        Modifier.fillMaxWidth().height(252.dp),
        back = { Halo(m.arts, Modifier.matchParentSize(), wide = true) },
    ) {
        Mark(m, Modifier.align(Alignment.TopEnd).padding(Space.l).width(128.dp))
        Column(Modifier.align(Alignment.BottomStart).padding(Space.l)) {
            T(title(m), style = huge)
            T(stats(m), style = Kit.t.sub, color = Kit.c.sub)
            Spacer(Modifier.height(Space.m))
            Discs(m.arts, 84.dp, stack = true)
        }
        Fab(Icons.Play, { g.deck.play(m.tracks, 0, From.Mix) }, Modifier.align(Alignment.BottomEnd).padding(Space.l), size = 48.dp)
    }
}

@Composable
private fun Cell(
    m: Mix,
    modifier: Modifier,
) {
    val nav = LocalNav.current
    val aura = m.kind == Mix.Kind.Daily
    Block({ nav.go(Key.Mix(m.id)) }, modifier, back = { if (aura) Halo(m.arts, Modifier.matchParentSize()) else Slate() }) {
        Column(Modifier.fillMaxSize().padding(Space.m), verticalArrangement = Arrangement.SpaceBetween) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Mark(m, Modifier.width(32.dp))
                    Spacer(Modifier.width(Space.s))
                    T(title(m), style = name, lines = 2)
                }
                T(stats(m), style = Kit.t.sub, color = Kit.c.sub)
            }
            Discs(m.arts, 42.dp)
        }
    }
}

@UnstableApi
@Composable
private fun Pill(m: Mix) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    Block({ nav.go(Key.Mix(m.id)) }, Modifier.fillMaxWidth(), back = { Clear() }) {
        Row(
            Modifier.padding(start = Space.s, end = Space.l, top = Space.s, bottom = Space.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Mark(m, Modifier.width(52.dp))
            Column(Modifier.weight(1f)) {
                T(title(m), style = name)
                T(stats(m), style = Kit.t.sub, color = Kit.c.sub)
            }
            Fab(Icons.Play, { g.deck.play(m.tracks, 0, From.Mix) }, size = 36.dp)
        }
    }
}
