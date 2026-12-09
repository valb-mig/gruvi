package gruvi.ui.mix

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.event.Ctx.From
import gruvi.infra.job.Jobs
import gruvi.mix.Blend
import gruvi.mix.Chef
import gruvi.taste.Trend
import gruvi.track.covers
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.Hero
import gruvi.ui.common.Oops
import gruvi.ui.common.Res
import gruvi.ui.common.Top
import gruvi.ui.common.count
import gruvi.ui.common.load
import gruvi.ui.home.huge
import gruvi.ui.kit.Action
import gruvi.ui.kit.Block
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Card
import gruvi.ui.kit.Chip
import gruvi.ui.kit.Clear
import gruvi.ui.kit.Dot
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Fab
import gruvi.ui.kit.Faces
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Halo
import gruvi.ui.kit.Header
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Seek
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.share.Swap
import kotlin.math.roundToInt

private const val SPLIT = 10
private val TILE = 100.dp
private val GAP = Space.m

private val Chef.Look.Cluster.title get() = genre?.replaceFirstChar { it.uppercase() } ?: artists.firstOrNull()?.name.orEmpty()

private val Chef.Look.Cluster.arts get() = mix?.tracks?.covers(3) ?: artists.mapNotNull { it.art }.take(3)

private val Chef.Look.Cluster.pct get() = "${(share * 100).roundToInt()}%"

@UnstableApi
@Composable
fun Taste() {
    val g = LocalGraph.current
    var tick by remember { mutableIntStateOf(0) }
    val res by load(tick) { g.chef.look() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val room = maxWidth - Space.l * 2
        val cols = ((room + GAP) / (TILE + GAP)).toInt().coerceIn(3, 6)
        val size = (room - GAP * (cols - 1)) / cols
        LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
            item { Top() }
            item { Head() }
            when (val r = res) {
                Res.Wait -> item { Busy() }
                is Res.Err -> item { Oops(r.e) { tick++ } }
                is Res.Ok -> look(r.v, cols, size) { tick++ }
            }
            item { Dial() }
            item { Swap() }
        }
    }
}

@UnstableApi
private fun LazyListScope.look(
    v: Chef.Look,
    cols: Int,
    size: Dp,
    again: () -> Unit,
) {
    if (v.artists.isEmpty()) {
        item { Empty(Icons.Pulse, stringResource(R.string.taste_empty), stringResource(R.string.taste_empty_sub)) }
        return
    }
    if (v.groups.isNotEmpty()) {
        item { Header(stringResource(R.string.groups), stringResource(R.string.groups_sub)) }
        item { Groups(v.groups) }
    }
    item { Header(stringResource(R.string.your_artists), stringResource(R.string.artists_sub)) }
    items(v.artists.chunked(cols)) { line ->
        Row(Modifier.padding(horizontal = Space.l, vertical = Space.s), horizontalArrangement = Arrangement.spacedBy(GAP)) {
            line.forEach { Who(it, size, again) }
        }
    }
}

@Composable
private fun Head() {
    val nav = LocalNav.current
    Column(Modifier.padding(bottom = Space.s)) {
        Hero(stringResource(R.string.taste), stringResource(R.string.taste_sub))
        Action(stringResource(R.string.moods), {
            nav.go(Key.Moods)
        }, Modifier.padding(horizontal = Space.l, vertical = Space.s), icon = Icons.Hourglass)
    }
}

@UnstableApi
@Composable
private fun Groups(list: List<Chef.Look.Cluster>) {
    val top = list.take(4)
    Column(Modifier.padding(horizontal = Space.l), verticalArrangement = Arrangement.spacedBy(GAP)) {
        Crowd(top.first(), Modifier.fillMaxWidth().height(208.dp), big = true)
        top.getOrNull(1)?.let { Crowd(it, Modifier.fillMaxWidth().height(132.dp)) }
        if (top.size > 2) {
            Row(Modifier.fillMaxWidth().height(132.dp), horizontalArrangement = Arrangement.spacedBy(GAP)) {
                top.drop(2).forEach { Crowd(it, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
        list.drop(4).forEach { Pill(it) }
    }
}

@Composable
private fun open(c: Chef.Look.Cluster): () -> Unit {
    val nav = LocalNav.current
    val first = c.artists.firstOrNull()
    return {
        c.mix?.let { nav.go(Key.Mix(it.id)) } ?: first?.id?.let { nav.go(Key.Artist(it.v, first.name)) }
    }
}

@UnstableApi
@Composable
private fun Crowd(
    c: Chef.Look.Cluster,
    modifier: Modifier,
    big: Boolean = false,
) {
    val g = LocalGraph.current
    Block(open(c), modifier, back = { Halo(c.arts, Modifier.matchParentSize(), wide = big) }) {
        Column(Modifier.fillMaxSize().padding(if (big) Space.l else Space.m), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    T(c.title, style = if (big) Kit.t.big else Kit.t.head.copy(fontWeight = FontWeight.Bold))
                    if (big) T(names(c.artists.take(4).map { it.name }), style = Kit.t.sub, color = Kit.c.sub, lines = 2)
                    if (c.daily) Chip(stringResource(R.string.becomes_daily), Modifier.padding(top = Space.xs), tone = Kit.c.text)
                }
                T(c.pct, style = if (big) huge else Kit.t.head.copy(fontWeight = FontWeight.Bold))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
                Faces(c.artists.take(if (big) 4 else 3).map { it.art }, if (big) 36.dp else 28.dp, Kit.c.bg)
                if (big) c.mix?.let { m -> Fab(Icons.Play, { g.deck.play(m.tracks, 0, From.Mix) }, size = 48.dp) }
            }
        }
    }
}

@Composable
private fun Pill(c: Chef.Look.Cluster) {
    Block(open(c), Modifier.fillMaxWidth(), back = { Clear() }) {
        Row(
            Modifier.padding(start = Space.s, end = Space.l, top = Space.s, bottom = Space.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Faces(c.artists.take(3).map { it.art }, 32.dp, Kit.c.bg)
            T(c.title, Modifier.weight(1f), style = Kit.t.strong.copy(fontWeight = FontWeight.Bold))
            if (c.daily) Dot(Kit.c.text, 6)
            T(c.pct, style = Kit.t.strong, color = Kit.c.sub)
        }
    }
}

@UnstableApi
@Composable
private fun Who(
    r: Chef.Look.Row,
    size: Dp,
    again: () -> Unit,
) {
    val nav = LocalNav.current
    val sheets = LocalSheets.current
    val a = r.artist
    val lib = stringResource(R.string.in_library)
    val sub = listOfNotNull(r.genre?.replaceFirstChar { it.uppercase() }, lib.takeIf { r.anchored }).joinToString(" · ")
    Card(
        a.art,
        a.name,
        sub.ifEmpty { null },
        { a.id?.let { nav.go(Key.Artist(it.v, a.name)) } },
        size = size,
        circle = true,
        long = { sheets.open { Less(a, again) } },
        mark = r.trend.takeIf { it != Trend.Flat }?.let { t -> @Composable { Arrow(t) } },
    )
}

@Composable
private fun Arrow(t: Trend) {
    val up = t == Trend.Up
    Glyph(if (up) Icons.Rise else Icons.Fall, size = 14.dp, tint = if (up) Kit.c.text else Kit.c.faint)
}

@UnstableApi
@Composable
private fun Dial() {
    val g = LocalGraph.current
    val ctx = LocalContext.current
    val nov by g.settings.novelty.collectAsState()
    val start = remember { nov }
    var sent by remember { mutableStateOf(false) }
    val (own, near, fresh) = Blend.quotas(SPLIT, nov)
    Box(Modifier.padding(horizontal = Space.l, vertical = Space.l).clip(RoundedCornerShape(Radius.xl))) {
        Clear()
        Column(Modifier.padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.m)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                T(stringResource(R.string.novelty), style = Kit.t.head)
                T(stringResource(R.string.split, SPLIT), style = Kit.t.sub, color = Kit.c.sub)
            }
            Row(Modifier.fillMaxWidth().height(20.dp), horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                val shape = RoundedCornerShape(Radius.s)
                repeat(SPLIT) { i ->
                    val cell = Modifier.weight(1f).fillMaxHeight()
                    Box(
                        when {
                            i < own -> cell.background(Kit.c.text, shape)
                            i < own + near -> cell.background(Kit.c.faint, shape)
                            else -> cell.border(1.5.dp, Kit.c.sub, shape)
                        },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                T(stringResource(R.string.split_own, own), style = Kit.t.sub, color = Kit.c.sub)
                T(count(R.plurals.near, near), style = Kit.t.sub, color = Kit.c.sub)
                T(count(R.plurals.fresh, fresh), style = Kit.t.sub, color = Kit.c.sub)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                T(stringResource(R.string.familiar), style = Kit.t.tiny, color = Kit.c.sub)
                Seek((nov * 1000).toLong(), 1000, { g.settings.novelty(it / 1000.0) }, Modifier.weight(1f))
                T(stringResource(R.string.discover), style = Kit.t.tiny, color = Kit.c.sub)
            }
            if (nov != start) {
                if (sent) {
                    Chip(stringResource(R.string.remaking), tone = Kit.c.text)
                } else {
                    Action(stringResource(R.string.remake), {
                        Jobs.soon(ctx)
                        sent = true
                    }, icon = Icons.Wave)
                }
            }
        }
    }
}
