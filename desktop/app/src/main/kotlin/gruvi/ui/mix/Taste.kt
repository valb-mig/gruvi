package gruvi.ui.mix

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import gruvi.mix.Chef
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.Hero
import gruvi.ui.common.Oops
import gruvi.ui.common.Res
import gruvi.ui.common.Top
import gruvi.ui.common.load
import gruvi.ui.kit.Action
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Chip
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Ghost
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Header
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Line
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Seek
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.res.R
import gruvi.ui.res.becomes_daily
import gruvi.ui.res.discover
import gruvi.ui.res.familiar
import gruvi.ui.res.groups
import gruvi.ui.res.groups_sub
import gruvi.ui.res.moods
import gruvi.ui.res.novelty
import gruvi.ui.res.novelty_sub
import gruvi.ui.res.remake
import gruvi.ui.res.remaking
import gruvi.ui.res.share
import gruvi.ui.res.taste
import gruvi.ui.res.taste_empty
import gruvi.ui.res.taste_empty_sub
import gruvi.ui.res.taste_sub
import gruvi.ui.res.your_artists
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
fun Taste() {
    val g = LocalGraph.current
    var tick by remember { mutableIntStateOf(0) }
    val res by load(tick) { g.chef.look() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
        item { Top() }
        item { Hero(stringResource(R.string.taste), stringResource(R.string.taste_sub)) }
        item { Knob() }
        item {
            val nav = LocalNav.current
            Action(stringResource(R.string.moods), { nav.go(Key.Moods) }, Modifier.padding(horizontal = Space.l), icon = Icons.Hourglass)
        }
        when (val r = res) {
            Res.Wait -> item { Busy() }
            is Res.Err -> item { Oops(r.e) { tick++ } }
            is Res.Ok -> look(r.v) { tick++ }
        }
    }
}

private fun LazyListScope.look(
    v: Chef.Look,
    again: () -> Unit,
) {
    if (v.artists.isEmpty()) {
        item { Empty(Icons.Pulse, stringResource(R.string.taste_empty), stringResource(R.string.taste_empty_sub)) }
        return
    }
    item { Header(stringResource(R.string.groups), stringResource(R.string.groups_sub), Icons.Library) }
    items(v.groups) { c -> Cluster(c) }
    item { Header(stringResource(R.string.your_artists), null, Icons.User) }
    val top = v.artists.maxOf { it.phase }.takeIf { it > 0 } ?: 1.0
    items(v.artists, key = { it.artist.id!!.v }) { r -> Who(r, (r.phase / top).toFloat(), again) }
}

@Composable
fun Novelty(modifier: Modifier = Modifier) {
    val g = LocalGraph.current
    val nov by g.settings.novelty.collectAsState()
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        T(stringResource(R.string.familiar), style = Kit.t.tiny, color = Kit.c.sub)
        Seek((nov * 1000).toLong(), 1000, { g.settings.novelty(it / 1000.0) }, Modifier.weight(1f))
        T(stringResource(R.string.discover), style = Kit.t.tiny, color = Kit.c.sub)
    }
}

@Composable
private fun Knob() {
    val g = LocalGraph.current
    var sent by remember { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = Space.l, vertical = Space.m), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        T(stringResource(R.string.novelty), style = Kit.t.head)
        T(stringResource(R.string.novelty_sub), style = Kit.t.sub, color = Kit.c.sub)
        Novelty()
        if (sent) {
            Chip(stringResource(R.string.remaking), tone = Kit.c.ok)
        } else {
            Action(stringResource(R.string.remake), {
                g.jobs.soon()
                sent = true
            }, icon = Icons.Wave)
        }
    }
}

@Composable
private fun Cluster(c: Chef.Look.Cluster) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.l, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Column(Modifier.weight(1f)) {
            c.genre?.let { T(it.replaceFirstChar { ch -> ch.uppercase() }, style = Kit.t.head) }
            T(names(c.artists.take(4).map { it.name }), style = Kit.t.strong, lines = 2)
            T(stringResource(R.string.share, (c.share * 100).roundToInt()), style = Kit.t.sub, color = Kit.c.sub)
        }
        if (c.daily) Chip(stringResource(R.string.becomes_daily), tone = Kit.c.ok)
    }
}

@Composable
private fun Who(
    r: Chef.Look.Row,
    f: Float,
    again: () -> Unit,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    Line(
        r.artist.name,
        null,
        { r.artist.id?.let { nav.go(Key.Artist(it.v, r.artist.name)) } },
        art = r.artist.art,
        circle = true,
        trail = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                if (r.anchored) Glyph(Icons.Library, size = 16.dp, tint = Kit.c.sub)
                Bar(f)
                Ghost(Icons.Close, {
                    g.bg.launch {
                        g.tracker.less(r.artist)
                        g.chef.refresh()
                    }
                    again()
                })
            }
        },
    )
}

@Composable
private fun Bar(f: Float) {
    Box(
        Modifier
            .width(64.dp)
            .height(4.dp)
            .clip(RoundedCornerShape(50))
            .background(Kit.c.line),
    ) {
        Box(
            Modifier
                .fillMaxWidth(f.coerceIn(0.05f, 1f))
                .fillMaxHeight()
                .background(Kit.c.text),
        )
    }
}
