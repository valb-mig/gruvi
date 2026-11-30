package gruvi.ui.moods

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.dp
import gruvi.event.Ctx.From
import gruvi.moods.Phase
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.LocalShell
import gruvi.ui.common.Hero
import gruvi.ui.common.Oops
import gruvi.ui.common.Res
import gruvi.ui.common.Top
import gruvi.ui.common.TrackLine
import gruvi.ui.common.current
import gruvi.ui.common.load
import gruvi.ui.kit.Action
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Header
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Mosaic
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Shelf
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.Tile
import gruvi.ui.kit.tap
import gruvi.ui.mix.names
import gruvi.ui.res.R
import gruvi.ui.res.back_in_time
import gruvi.ui.res.moods
import gruvi.ui.res.moods_empty
import gruvi.ui.res.moods_empty_sub
import gruvi.ui.res.moods_sub
import gruvi.ui.res.phase_songs
import gruvi.ui.res.send
import gruvi.ui.res.your_month
import gruvi.ui.res.your_phases
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun Moods() {
    val g = LocalGraph.current
    var retry by remember { mutableIntStateOf(0) }
    val res by load(retry) { g.moods.months() to g.moods.phases() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
        item { Top() }
        item { Hero(stringResource(R.string.moods), stringResource(R.string.moods_sub)) }
        when (val r = res) {
            Res.Wait -> item { Busy() }
            is Res.Err -> item { Oops(r.e) { retry++ } }
            is Res.Ok -> {
                val (months, phases) = r.v
                if (months.isEmpty() && phases.isEmpty()) {
                    item { Empty(Icons.Hourglass, stringResource(R.string.moods_empty), stringResource(R.string.moods_empty_sub)) }
                }
                if (months.isNotEmpty()) item { Months(months) }
                if (phases.isNotEmpty()) item { Header(stringResource(R.string.your_phases), null, Icons.Hourglass) }
                itemsIndexed(phases, key = { _, p -> p.from.toString() }) { i, p -> Stop(p, i == 0, i == phases.lastIndex) }
            }
        }
    }
}

@Composable
fun Months(months: List<Pair<Int, Int>>) {
    val nav = LocalNav.current
    Shelf(stringResource(R.string.your_month), null, Icons.Hourglass) {
        items(months, key = { "${it.first}-${it.second}" }) { (y, m) ->
            Tile(month(m), "$y", { nav.go(Key.Recap(y, m)) }, size = 120.dp) {
                Box(
                    Modifier
                        .size(120.dp)
                        .clip(RoundedCornerShape(Radius.l))
                        .background(Kit.c.raised),
                    contentAlignment = Alignment.Center,
                ) { T(month(m, true), style = Kit.t.title) }
            }
        }
    }
}

@Composable
private fun Stop(
    p: Phase,
    first: Boolean,
    last: Boolean,
) {
    val nav = LocalNav.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(112.dp)
            .tap(press = 0.98f) { nav.go(Key.Phase(p.from.toString())) }
            .padding(horizontal = Space.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(24.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
            Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.width(2.dp).weight(1f).background(if (first) Kit.c.bg else Kit.c.line))
                Box(Modifier.size(12.dp).clip(CircleShape).background(if (first) Kit.c.text else Kit.c.sub))
                Box(Modifier.width(2.dp).weight(1f).background(if (last) Kit.c.bg else Kit.c.line))
            }
        }
        Spacer(Modifier.width(Space.m))
        Mosaic(p.songs.map { it.art }, 80.dp)
        Spacer(Modifier.width(Space.m))
        Column(Modifier.weight(1f)) {
            T(period(p), style = Kit.t.tiny, color = Kit.c.sub)
            T(p.genre?.replaceFirstChar { it.uppercase() } ?: names(p.artists.map { it.name }), style = Kit.t.head, lines = 2)
            T(mins(p.ms), style = Kit.t.sub, color = Kit.c.sub)
        }
    }
}

@Composable
fun PhasePage(k: Key.Phase) {
    val g = LocalGraph.current
    val scope = rememberCoroutineScope()
    val shell = LocalShell.current
    val layer = rememberGraphicsLayer()
    val on = current()
    val res by load(k.from) { g.moods.phases().firstOrNull { it.from.toString() == k.from } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
        item { Top() }
        val p = (res as? Res.Ok)?.v
        if (p == null) {
            item { Busy() }
            return@LazyColumn
        }
        item {
            Column(Modifier.padding(horizontal = 56.dp, vertical = Space.s)) { PhaseCard(p, layer) }
        }
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(Space.l),
                horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.CenterHorizontally),
            ) {
                Action(stringResource(R.string.back_in_time), { g.deck.play(p.songs, 0, From.Mix) }, icon = Icons.PlayFill, main = true)
                Action(stringResource(R.string.send), { scope.launch { kept(shell, send(layer, "fase-${p.from}")) } }, icon = Icons.Share)
            }
        }
        item { Header(stringResource(R.string.phase_songs)) }
        itemsIndexed(p.songs, key = { i, t -> "$i${t.id.v}" }) { i, t ->
            TrackLine(t, From.Mix, t.id.v == on, { g.deck.play(p.songs, i, From.Mix) })
        }
    }
}
