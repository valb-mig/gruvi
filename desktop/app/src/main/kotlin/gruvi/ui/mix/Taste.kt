package gruvi.ui.mix

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import gruvi.event.Ctx.From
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
import gruvi.ui.res.R
import gruvi.ui.res.artists_sub
import gruvi.ui.res.becomes_daily
import gruvi.ui.res.discover
import gruvi.ui.res.familiar
import gruvi.ui.res.fresh
import gruvi.ui.res.groups
import gruvi.ui.res.groups_sub
import gruvi.ui.res.in_library
import gruvi.ui.res.moods
import gruvi.ui.res.my_taste
import gruvi.ui.res.near
import gruvi.ui.res.novelty
import gruvi.ui.res.remake
import gruvi.ui.res.remaking
import gruvi.ui.res.split
import gruvi.ui.res.split_own
import gruvi.ui.res.taste
import gruvi.ui.res.taste_empty
import gruvi.ui.res.taste_empty_sub
import gruvi.ui.res.taste_sub
import gruvi.ui.res.your_artists
import gruvi.ui.share.mine
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val SPLIT = 10
private val TILE = 150.dp
private val GAP = Space.m

private val Chef.Look.Cluster.title get() = genre?.replaceFirstChar { it.uppercase() } ?: artists.firstOrNull()?.name.orEmpty()

private val Chef.Look.Cluster.arts get() = mix?.tracks?.covers(3) ?: artists.mapNotNull { it.art }.take(3)

private val Chef.Look.Cluster.pct get() = "${(share * 100).roundToInt()}%"

@Composable
fun Taste() {
    val g = LocalGraph.current
    var tick by remember { mutableIntStateOf(0) }
    val res by load(tick) { g.chef.look() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val room = maxWidth - Space.l * 2
        val cols = ((room + GAP) / (TILE + GAP)).toInt().coerceIn(3, 8)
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
        }
    }
}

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
    val share = mine()
    Column(Modifier.padding(bottom = Space.m)) {
        Hero(stringResource(R.string.taste), stringResource(R.string.taste_sub))
        Row(Modifier.padding(horizontal = Space.l, vertical = Space.s), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            Action(stringResource(R.string.moods), { nav.go(Key.Moods) }, icon = Icons.Hourglass)
            Action(stringResource(R.string.my_taste), share, icon = Icons.Share)
        }
    }
}

@Composable
private fun Groups(list: List<Chef.Look.Cluster>) {
    val top = list.take(4)
    Column(Modifier.padding(horizontal = Space.l), verticalArrangement = Arrangement.spacedBy(GAP)) {
        Row(Modifier.fillMaxWidth().height(356.dp), horizontalArrangement = Arrangement.spacedBy(GAP)) {
            Crowd(top.first(), Modifier.weight(1f).fillMaxHeight(), big = true)
            if (top.size > 1) {
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(GAP)) {
                    Crowd(top[1], Modifier.weight(1f).fillMaxWidth())
                    if (top.size > 2) {
                        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(GAP)) {
                            top.drop(2).forEach { Crowd(it, Modifier.weight(1f).fillMaxHeight()) }
                        }
                    }
                }
            }
        }
        list.drop(4).chunked(3).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(GAP)) {
                line.forEach { Pill(it, Modifier.weight(1f)) }
                repeat(3 - line.size) { Spacer(Modifier.weight(1f)) }
            }
        }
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

@Composable
private fun Crowd(
    c: Chef.Look.Cluster,
    modifier: Modifier,
    big: Boolean = false,
) {
    val g = LocalGraph.current
    Block(open(c), modifier, back = { Halo(c.arts, false, Modifier.matchParentSize()) }) {
        Column(Modifier.fillMaxSize().padding(if (big) Space.xl else Space.l), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    T(c.title, style = if (big) Kit.t.big else Kit.t.head)
                    if (big) T(names(c.artists.take(4).map { it.name }), style = Kit.t.body, color = Kit.c.sub, lines = 2)
                    if (c.daily) Chip(stringResource(R.string.becomes_daily), Modifier.padding(top = Space.xs), tone = Kit.c.text)
                }
                T(c.pct, style = if (big) huge else Kit.t.big)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
                Faces(c.artists.take(if (big) 4 else 3).map { it.art }, if (big) 44.dp else 32.dp, Kit.c.bg)
                c.mix?.let { m -> Fab(Icons.PlayFill, { g.deck.play(m.tracks, 0, From.Mix) }, size = if (big) 48.dp else 36.dp) }
            }
        }
    }
}

@Composable
private fun Pill(
    c: Chef.Look.Cluster,
    modifier: Modifier,
) {
    Block(open(c), modifier, back = { Clear() }) {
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

@Composable
private fun Novelty(modifier: Modifier = Modifier) {
    val g = LocalGraph.current
    val nov by g.settings.novelty.collectAsState()
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        T(stringResource(R.string.familiar), style = Kit.t.tiny, color = Kit.c.sub)
        Seek((nov * 1000).toLong(), 1000, { g.settings.novelty(it / 1000.0) }, Modifier.weight(1f))
        T(stringResource(R.string.discover), style = Kit.t.tiny, color = Kit.c.sub)
    }
}

@Composable
fun Dial(modifier: Modifier = Modifier.padding(horizontal = Space.l, vertical = Space.xl).widthIn(max = 560.dp)) {
    val g = LocalGraph.current
    val nov by g.settings.novelty.collectAsState()
    val start = remember { nov }
    var sent by remember { mutableStateOf(false) }
    val (own, near, fresh) = Blend.quotas(SPLIT, nov)
    Box(modifier.clip(RoundedCornerShape(Radius.xl))) {
        Clear()
        Column(Modifier.padding(Space.xl), verticalArrangement = Arrangement.spacedBy(Space.l)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                T(stringResource(R.string.novelty), style = Kit.t.head)
                T(stringResource(R.string.split, SPLIT), style = Kit.t.sub, color = Kit.c.sub)
            }
            Row(Modifier.fillMaxWidth().height(24.dp), horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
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
            Row(horizontalArrangement = Arrangement.spacedBy(Space.l)) {
                T(stringResource(R.string.split_own, own), style = Kit.t.sub, color = Kit.c.sub)
                T(count(R.plurals.near, near), style = Kit.t.sub, color = Kit.c.sub)
                T(count(R.plurals.fresh, fresh), style = Kit.t.sub, color = Kit.c.sub)
            }
            Novelty()
            if (nov != start) {
                if (sent) {
                    Chip(stringResource(R.string.remaking), tone = Kit.c.text)
                } else {
                    Action(stringResource(R.string.remake), {
                        g.jobs.soon()
                        sent = true
                    }, icon = Icons.Wave)
                }
            }
        }
    }
}
