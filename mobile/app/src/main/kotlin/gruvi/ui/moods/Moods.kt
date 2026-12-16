package gruvi.ui.moods

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.event.Ctx.From
import gruvi.moods.Phase
import gruvi.moods.Recap
import gruvi.track.Art
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.Find
import gruvi.ui.common.Hero
import gruvi.ui.common.Oops
import gruvi.ui.common.Res
import gruvi.ui.common.Top
import gruvi.ui.common.TrackLine
import gruvi.ui.common.count
import gruvi.ui.common.current
import gruvi.ui.common.load
import gruvi.ui.home.huge
import gruvi.ui.kit.Action
import gruvi.ui.kit.Backdrop
import gruvi.ui.kit.Bare
import gruvi.ui.kit.Block
import gruvi.ui.kit.Bones
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Clear
import gruvi.ui.kit.Dot
import gruvi.ui.kit.Edge
import gruvi.ui.kit.Fab
import gruvi.ui.kit.Faces
import gruvi.ui.kit.Halo
import gruvi.ui.kit.Header
import gruvi.ui.kit.Hollow
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Shelf
import gruvi.ui.kit.Sky
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.Tile
import gruvi.ui.kit.rim
import gruvi.ui.kit.span
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val BAR = 132.dp
private const val HOUR = 3_600_000L

private val giant
    @Composable get() = Kit.t.big.copy(fontSize = 44.sp, lineHeight = 46.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.5).sp)

private val tag
    @Composable get() = Kit.t.strong.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold)

@UnstableApi
@Composable
fun Moods() {
    val g = LocalGraph.current
    var retry by remember { mutableIntStateOf(0) }
    val res by load(retry) { withContext(Dispatchers.Default) { g.moods.recaps(24) } to g.moods.phases() }
    val lead = (res as? Res.Ok)?.v?.first?.firstOrNull()
    Box(Modifier.fillMaxSize()) {
        Backdrop(lead?.songs?.firstOrNull()?.first?.art, Kit.c.bg, Modifier.fillMaxWidth().height(460.dp))
        LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad, verticalArrangement = Arrangement.spacedBy(Space.m)) {
            item { Top() }
            item { Hero(stringResource(R.string.moods), stringResource(R.string.moods_sub), style = huge) }
            when (val r = res) {
                Res.Wait -> item { Busy() }
                is Res.Err -> item { Oops(r.e) { retry++ } }
                is Res.Ok -> {
                    val (months, phases) = r.v
                    if (months.isEmpty() && phases.isEmpty()) {
                        item {
                            Hollow(Bare.Moods, Bones.Year, stringResource(R.string.moods_empty), stringResource(R.string.moods_empty_sub)) {
                                Find(main = false)
                            }
                        }
                    } else {
                        val now = months.firstOrNull { it.live }?.let { it.year to it.month }
                        val top = months.maxOfOrNull { it.ms }?.coerceAtLeast(1) ?: 1
                        val spans = phases.flatMap { listOf(it.from.year, it.to.year) }
                        val years = (months.map { it.year } + spans).distinct().sortedDescending()
                        months.firstOrNull()?.let { m -> item { Lead(m, months.getOrNull(1)) } }
                        item {
                            val sum = "${count(R.plurals.heard, months.size)} · ${count(R.plurals.phases, phases.size)}"
                            Header(stringResource(R.string.your_year), sum)
                        }
                        items(years, key = { "y$it" }) { y -> Year(y, months.filter { it.year == y }, now, top) }
                        if (phases.isNotEmpty()) item { Phases(phases) }
                    }
                }
            }
        }
    }
}

private fun Recap.faces(n: Int): List<Art?> =
    artists.take(n).map { (a, _) -> a.art ?: songs.firstOrNull { (t, _) -> t.artists.any { it.id == a.id } }?.first?.art }

@UnstableApi
@Composable
private fun Lead(
    r: Recap,
    before: Recap?,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val covers = r.songs.take(3).mapNotNull { it.first.art }
    val faces = r.faces(3)
    Block(
        { nav.go(Key.Recap(r.year, r.month)) },
        Modifier.padding(horizontal = Space.l).fillMaxWidth(),
        back = { Halo(covers, Modifier.matchParentSize(), wide = true) },
    ) {
        Column(Modifier.padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.m)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                T(month(r.month), style = giant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                    T("${r.year}", style = Kit.t.body, color = Kit.c.sub)
                    if (r.live) {
                        Dot(Kit.c.text, 6)
                        T(stringResource(R.string.live), style = Kit.t.tiny.copy(fontWeight = FontWeight.SemiBold))
                    }
                }
            }
            if (faces.isNotEmpty()) Faces(faces, 40.dp, Kit.c.bg)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                Numbers(r, before, Modifier.weight(1f))
                Fab(Icons.PlayFill, { g.deck.play(r.songs.map { it.first }, 0, From.Mix) }, size = 48.dp)
            }
        }
    }
}

@Composable
private fun Numbers(
    r: Recap,
    before: Recap?,
    modifier: Modifier,
) {
    val change =
        r.prev?.takeIf { it >= HOUR }?.let { p ->
            val d = ((r.ms - p) * 100.0 / p).roundToInt()
            val name = month(before?.month ?: if (r.month == 1) 12 else r.month - 1).lowercase()
            (if (d >= 0) "+$d%" else "$d%") to stringResource(R.string.than_month, name)
        }
    val most = r.parts.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.key
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(Space.l), verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Number(span(r.ms), stringResource(R.string.heard_word))
        Number("${r.days}", pluralStringResource(R.plurals.day_word, r.days))
        Number("${r.plays}", pluralStringResource(R.plurals.play_word, r.plays))
        if (r.news > 0) Number("${r.news}", pluralStringResource(R.plurals.fresh_word, r.news))
        change?.let { (v, k) -> Number(v, k) }
        most?.let { p ->
            Number(part(p).replaceFirstChar { it.uppercase() }, stringResource(R.string.most_part)) { Sky(p, Modifier.width(18.dp)) }
        }
    }
}

@Composable
private fun Number(
    value: String,
    key: String,
    lead: @Composable () -> Unit = {},
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        T(value, style = Kit.t.head.copy(fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            lead()
            T(key, style = Kit.t.sub, color = Kit.c.text.copy(alpha = 0.72f))
        }
    }
}

@Composable
private fun Year(
    year: Int,
    months: List<Recap>,
    now: Pair<Int, Int>?,
    top: Long,
) {
    Column(Modifier.padding(horizontal = Space.l), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        T("$year", style = tag, color = if (now?.first == year) Kit.c.text else Kit.c.sub)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            (1..12).forEach { m -> Pillar(year, m, months.firstOrNull { it.month == m }, now == year to m, top) }
        }
    }
}

@Composable
private fun RowScope.Pillar(
    year: Int,
    m: Int,
    r: Recap?,
    current: Boolean,
    top: Long,
) {
    val nav = LocalNav.current
    val shape = RoundedCornerShape(Radius.s)
    val name = month(m, true).lowercase()
    val small = Kit.t.tiny.copy(fontWeight = FontWeight.SemiBold)
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (r == null) {
            Box(Modifier.fillMaxWidth().height(4.dp).background(Kit.c.line, CircleShape))
            T(name, style = small, color = Kit.c.faint)
            return@Column
        }
        Block(
            { nav.go(Key.Recap(year, m)) },
            Modifier.fillMaxWidth().height(BAR * (r.ms.toFloat() / top).coerceAtLeast(0.08f)),
            shape,
            back = {
                Halo(r.songs.take(3).mapNotNull { it.first.art }, Modifier.matchParentSize())
                if (current) Edge(rim, shape, 1.5.dp)
            },
        ) {}
        T(name, style = small, color = if (current) Kit.c.text else Kit.c.sub)
    }
}

@Composable
private fun Phases(list: List<Phase>) {
    val nav = LocalNav.current
    FlowRow(
        Modifier.padding(horizontal = Space.l, vertical = Space.s),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        verticalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        list.forEach { p ->
            val arts = p.artists.take(2).map { a -> a.art ?: p.songs.firstOrNull { t -> t.artists.any { it.id == a.id } }?.art }
            val title = p.genre?.replaceFirstChar { it.uppercase() } ?: p.artists.firstOrNull()?.name.orEmpty()
            Block({ nav.go(Key.Phase(p.from.toString())) }, Modifier.heightIn(min = 44.dp), CircleShape, back = { Clear() }) {
                Row(
                    Modifier.padding(start = Space.xs, end = Space.m, top = Space.xs, bottom = Space.xs).heightIn(min = 36.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                ) {
                    Faces(arts, 24.dp, Kit.c.bg)
                    T(title, style = tag)
                    T(period(p), style = Kit.t.tiny, color = Kit.c.sub)
                }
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

@UnstableApi
@Composable
fun PhasePage(k: Key.Phase) {
    val g = LocalGraph.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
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
                Action(stringResource(R.string.send), { scope.launch { send(ctx, layer, "fase-${p.from}") } }, icon = Icons.Share)
            }
        }
        item { Header(stringResource(R.string.phase_songs)) }
        itemsIndexed(p.songs, key = { i, t -> "$i${t.id.v}" }) { i, t ->
            TrackLine(t, From.Mix, t.id.v == on, { g.deck.play(p.songs, i, From.Mix) })
        }
    }
}
