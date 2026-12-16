package gruvi.ui.mix

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import gruvi.ui.common.Find
import gruvi.ui.common.Hero
import gruvi.ui.common.Oops
import gruvi.ui.common.Res
import gruvi.ui.common.Top
import gruvi.ui.common.count
import gruvi.ui.common.load
import gruvi.ui.home.huge
import gruvi.ui.kit.Action
import gruvi.ui.kit.Backdrop
import gruvi.ui.kit.Bare
import gruvi.ui.kit.Block
import gruvi.ui.kit.Bones
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Chip
import gruvi.ui.kit.Clear
import gruvi.ui.kit.Discs
import gruvi.ui.kit.Fab
import gruvi.ui.kit.Faces
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Halo
import gruvi.ui.kit.Header
import gruvi.ui.kit.Hollow
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Line
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Seek
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.glass
import gruvi.ui.kit.tap
import gruvi.ui.share.Swap
import kotlin.math.roundToInt

private const val SPLIT = 10
private const val SHOWN = 12
private val GAP = Space.m

private val title
    @Composable get() = Kit.t.strong.copy(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)

private val Chef.Look.Cluster.title get() = genre?.replaceFirstChar { it.uppercase() } ?: artists.firstOrNull()?.name.orEmpty()

private val Chef.Look.Cluster.arts get() = mix?.tracks?.covers(3) ?: artists.mapNotNull { it.art }.take(3)

private val Chef.Look.Cluster.pct get() = "${(share * 100).roundToInt()}%"

@UnstableApi
@Composable
fun Taste() {
    val g = LocalGraph.current
    var tick by remember { mutableIntStateOf(0) }
    val res by load(tick) { g.chef.look() }
    val v = (res as? Res.Ok)?.v
    Box(Modifier.fillMaxSize()) {
        Backdrop(v?.groups?.firstOrNull()?.arts?.firstOrNull(), Kit.c.bg, Modifier.fillMaxWidth().height(460.dp))
        LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad, verticalArrangement = Arrangement.spacedBy(Space.m)) {
            item { Top() }
            item { Head() }
            when (val r = res) {
                Res.Wait -> item { Busy() }
                is Res.Err -> item { Oops(r.e) { tick++ } }
                is Res.Ok -> look(r.v) { tick++ }
            }
            item { Swap() }
        }
    }
}

@UnstableApi
private fun LazyListScope.look(
    v: Chef.Look,
    again: () -> Unit,
) {
    if (v.artists.isEmpty()) {
        item {
            Hollow(Bare.Taste, Bones.Groups, stringResource(R.string.taste_empty), stringResource(R.string.taste_empty_sub)) {
                Find(main = false)
            }
        }
        item { Dial() }
        return
    }
    if (v.groups.isNotEmpty()) {
        item {
            Column {
                Header(stringResource(R.string.groups), stringResource(R.string.groups_sub))
                Groups(v.groups)
            }
        }
    }
    item { Dial() }
    item { People(v.artists, again) }
}

@Composable
private fun Head() {
    val nav = LocalNav.current
    Row(Modifier.fillMaxWidth().padding(end = Space.l), verticalAlignment = Alignment.Bottom) {
        Hero(stringResource(R.string.taste), stringResource(R.string.taste_sub), Modifier.weight(1f), style = huge)
        Btn(Icons.Hourglass, { nav.go(Key.Moods) }, Modifier.padding(bottom = Space.s), 44.dp, 20.dp, bg = glass)
    }
}

@UnstableApi
@Composable
private fun Groups(list: List<Chef.Look.Cluster>) {
    Column(Modifier.padding(horizontal = Space.l), verticalArrangement = Arrangement.spacedBy(GAP)) {
        Crowd(list.first(), Modifier.fillMaxWidth().height(272.dp), big = true)
        list.drop(1).chunked(2).forEach { line ->
            Row(Modifier.fillMaxWidth().height(196.dp), horizontalArrangement = Arrangement.spacedBy(GAP)) {
                line.forEach { Crowd(it, Modifier.weight(1f).fillMaxHeight()) }
                if (line.size == 1) Spacer(Modifier.weight(1f))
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

@UnstableApi
@Composable
private fun Crowd(
    c: Chef.Look.Cluster,
    modifier: Modifier,
    big: Boolean = false,
) {
    val g = LocalGraph.current
    val sub = listOfNotNull(
        stringResource(R.string.of_all, c.pct),
        stringResource(R.string.becomes_daily).takeIf {
            c.daily
        },
    ).joinToString(" · ")
    Block(open(c), modifier, back = { Halo(c.arts, Modifier.matchParentSize(), wide = big) }) {
        Column(Modifier.fillMaxSize().padding(if (big) Space.l else Space.m), verticalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                T(c.title, style = if (big) huge else title, lines = if (big) 1 else 2)
                T(sub, style = Kit.t.sub, color = Kit.c.sub, lines = 2)
                if (big) Faces(c.artists.take(4).map { it.art }, 28.dp, Kit.c.bg, Modifier.padding(top = Space.s))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
                Discs(c.arts, if (big) 84.dp else 52.dp, stack = true)
                if (big) c.mix?.let { m -> Fab(Icons.Play, { g.deck.play(m.tracks, 0, From.Mix) }, size = 48.dp) }
            }
        }
    }
}

@UnstableApi
@Composable
private fun People(
    rows: List<Chef.Look.Row>,
    again: () -> Unit,
) {
    var all by remember { mutableStateOf(false) }
    Box(Modifier.padding(horizontal = Space.l).fillMaxWidth().clip(RoundedCornerShape(Radius.xl))) {
        Clear()
        Column(Modifier.padding(vertical = Space.m)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                T(stringResource(R.string.your_artists), Modifier.weight(1f), style = title)
                T("${rows.size}", style = Kit.t.sub, color = Kit.c.sub)
            }
            (if (all) rows else rows.take(SHOWN)).forEachIndexed { i, r -> Who(i, r, again) }
            if (rows.size > SHOWN) {
                Row(
                    Modifier.padding(horizontal = Space.s).tap(press = 0.98f) { all = !all }.padding(Space.s),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.xs),
                ) {
                    val label = if (all) stringResource(R.string.fewer) else stringResource(R.string.see_all_n, rows.size)
                    T(label, style = Kit.t.sub.copy(fontWeight = FontWeight.SemiBold), color = Kit.c.sub)
                    Glyph(Icons.Down, Modifier.graphicsLayer { rotationZ = if (all) 180f else 0f }, size = 14.dp, tint = Kit.c.sub)
                }
            }
        }
    }
}

@UnstableApi
@Composable
private fun Who(
    i: Int,
    r: Chef.Look.Row,
    again: () -> Unit,
) {
    val nav = LocalNav.current
    val sheets = LocalSheets.current
    val a = r.artist
    val lib = stringResource(R.string.in_library)
    val sub = listOfNotNull(r.genre?.replaceFirstChar { it.uppercase() }, lib.takeIf { r.anchored }).joinToString(" · ")
    Line(
        a.name,
        sub.ifEmpty { null },
        { a.id?.let { nav.go(Key.Artist(it.v, a.name)) } },
        art = a.art,
        circle = true,
        lead = { T("${i + 1}", Modifier.width(18.dp), style = Kit.t.tiny, color = Kit.c.faint, align = TextAlign.End) },
        trail = r.trend.takeIf { it != Trend.Flat }?.let { t -> @Composable { Arrow(t) } },
        long = { sheets.open { Less(a, again) } },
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
    Box(Modifier.padding(horizontal = Space.l).clip(RoundedCornerShape(Radius.xl))) {
        Clear()
        Column(Modifier.padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.m)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                T(stringResource(R.string.novelty), style = title)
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
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.m), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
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
