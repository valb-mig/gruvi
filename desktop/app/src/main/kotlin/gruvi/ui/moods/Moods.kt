package gruvi.ui.moods

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gruvi.event.Ctx.From
import gruvi.moods.Phase
import gruvi.moods.Recap
import gruvi.track.Art
import gruvi.track.Artist
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.LocalShell
import gruvi.ui.common.Find
import gruvi.ui.common.Hero
import gruvi.ui.common.Oops
import gruvi.ui.common.Res
import gruvi.ui.common.Top
import gruvi.ui.common.TrackLine
import gruvi.ui.common.count
import gruvi.ui.common.current
import gruvi.ui.common.kept
import gruvi.ui.common.load
import gruvi.ui.common.photos
import gruvi.ui.home.huge
import gruvi.ui.kit.Action
import gruvi.ui.kit.Backdrop
import gruvi.ui.kit.Bare
import gruvi.ui.kit.Block
import gruvi.ui.kit.Bones
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Clear
import gruvi.ui.kit.Discs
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
import gruvi.ui.kit.Sky
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.rim
import gruvi.ui.kit.span
import gruvi.ui.mix.names
import gruvi.ui.res.R
import gruvi.ui.res.back_in_time
import gruvi.ui.res.day_word
import gruvi.ui.res.days
import gruvi.ui.res.fresh_word
import gruvi.ui.res.heard
import gruvi.ui.res.heard_word
import gruvi.ui.res.live
import gruvi.ui.res.moods
import gruvi.ui.res.moods_empty
import gruvi.ui.res.moods_empty_sub
import gruvi.ui.res.moods_sub
import gruvi.ui.res.most_part
import gruvi.ui.res.phase_songs
import gruvi.ui.res.phases
import gruvi.ui.res.play_word
import gruvi.ui.res.see_month
import gruvi.ui.res.send
import gruvi.ui.res.than_month
import gruvi.ui.res.your_year
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private val BAR = 168.dp
private const val HOUR = 3_600_000L

private val giant
    @Composable get() = Kit.t.big.copy(fontSize = 64.sp, lineHeight = 64.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-2).sp)

internal val label
    @Composable get() = Kit.t.strong.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)

private val tag
    @Composable get() = Kit.t.strong.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold)

@Composable
fun Moods() {
    val g = LocalGraph.current
    var retry by remember { mutableIntStateOf(0) }
    val res by load(retry) { withContext(Dispatchers.Default) { g.moods.recaps(24) } to g.moods.phases() }
    val lead = (res as? Res.Ok)?.v?.first?.firstOrNull()
    Box(Modifier.fillMaxSize().background(Kit.c.bg)) {
        Backdrop(lead?.songs?.firstOrNull()?.first?.art, Kit.c.bg, Modifier.fillMaxWidth().height(460.dp))
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = Space.xl, bottom = Pad.calculateBottomPadding())) {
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
                        item { Ruler(months, phases) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Ruler(
    months: List<Recap>,
    phases: List<Phase>,
) {
    val shown = months.take(1).flatMap { r -> r.artists.take(3).map { it.first } } + phases.flatMap { it.artists.take(2) }
    val who = photos(shown).mapNotNull { a -> a.id?.let { id -> a.art?.let { id to it } } }.toMap()
    val face = { a: Artist -> a.art ?: a.id?.let(who::get) }
    val now = months.firstOrNull { it.live }?.let { it.year to it.month }
    val top = months.maxOfOrNull { it.ms }?.coerceAtLeast(1) ?: 1
    val years = (months.map { it.year } + phases.flatMap { listOf(it.from.year, it.to.year) }).distinct().sortedDescending()
    Column(Modifier.padding(top = Space.m), verticalArrangement = Arrangement.spacedBy(Space.xl)) {
        months.firstOrNull()?.let { Lead(it, months.getOrNull(1), face) }
        Column {
            Header(stringResource(R.string.your_year), "${count(R.plurals.heard, months.size)} · ${count(R.plurals.phases, phases.size)}")
            Column(Modifier.padding(horizontal = Space.l), verticalArrangement = Arrangement.spacedBy(Space.xxl)) {
                years.forEach { y ->
                    Year(y, months.filter { it.year == y }, phases.filter { y in it.from.year..it.to.year }, now, top, face)
                }
            }
        }
    }
}

@Composable
private fun Lead(
    r: Recap,
    before: Recap?,
    face: (Artist) -> Art?,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val who = r.artists.take(3).map { it.first }
    val arts = who.mapNotNull(face)
    val covers = r.songs.take(3).mapNotNull { it.first.art }
    val open = { nav.go(Key.Recap(r.year, r.month)) }
    Block(
        open,
        Modifier.padding(horizontal = Space.l).fillMaxWidth(),
        RoundedCornerShape(32.dp),
        back = { Halo(covers, true, Modifier.matchParentSize()) },
    ) {
        Discs(covers, 128.dp, Modifier.align(Alignment.TopEnd).padding(Space.xl), stack = true)
        Column(Modifier.padding(Space.xl), verticalArrangement = Arrangement.spacedBy(Space.m)) {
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
            if (arts.isEmpty()) T(names(who.map { it.name }), style = Kit.t.body, color = Kit.c.sub) else Faces(arts, 44.dp, Kit.c.bg)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Space.l)) {
                Numbers(r, before, Modifier.weight(1f))
                Action(stringResource(R.string.see_month), open, icon = Icons.Clock)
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
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(Space.xl), verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Number(span(r.ms), stringResource(R.string.heard_word))
        Number("${r.days}", pluralStringResource(R.plurals.day_word, r.days))
        Number("${r.plays}", pluralStringResource(R.plurals.play_word, r.plays))
        if (r.news > 0) Number("${r.news}", pluralStringResource(R.plurals.fresh_word, r.news))
        change?.let { (v, k) -> Number(v, k) }
        most?.let { p ->
            Number(part(p).replaceFirstChar { it.uppercase() }, stringResource(R.string.most_part)) { Sky(p, Modifier.width(20.dp)) }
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
        T(value, style = Kit.t.head.copy(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold))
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
    phases: List<Phase>,
    now: Pair<Int, Int>?,
    top: Long,
    face: (Artist) -> Art?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            T(
                "$year",
                Modifier.width(56.dp).padding(bottom = 26.dp),
                style = label,
                color = if (now?.first == year) Kit.c.text else Kit.c.sub,
            )
            Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                (1..12).forEach { m -> Pillar(year, m, months.firstOrNull { it.month == m }, now == year to m, top) }
            }
        }
        if (phases.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                Spacer(Modifier.width(56.dp))
                Lanes(year, phases, face, Modifier.weight(1f))
            }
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
    val shape = RoundedCornerShape(Radius.m)
    val name = month(m, true).lowercase()
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.s)) {
        if (r == null) {
            Box(Modifier.fillMaxWidth().height(4.dp).background(Kit.c.line, CircleShape))
            T(name, style = tag, color = Kit.c.faint)
            return@Column
        }
        T(brief(r.ms), style = Kit.t.tiny.copy(fontWeight = FontWeight.SemiBold), color = Kit.c.sub)
        Block(
            { nav.go(Key.Recap(year, m)) },
            Modifier.fillMaxWidth().height(BAR * (r.ms.toFloat() / top).coerceAtLeast(0.08f)),
            shape,
            back = {
                Halo(r.songs.take(3).mapNotNull { it.first.art }, false, Modifier.matchParentSize())
                if (current) Edge(rim, shape, 1.5.dp)
            },
        ) {}
        T(name, style = tag, color = if (current) Kit.c.text else Kit.c.sub)
    }
}

private data class Slot(
    val p: Phase,
    val start: Int,
    val end: Int,
    val lane: Int,
)

private fun slots(
    year: Int,
    list: List<Phase>,
): List<Slot> {
    val ends = mutableListOf<Int>()
    return list
        .map { p ->
            val start = if (p.from.year < year) 0 else p.from.monthValue - 1
            val end = if (p.to.year > year) 11 else p.to.monthValue - 1
            when {
                end > start -> Triple(p, start, end)
                start == 11 -> Triple(p, 10, 11)
                else -> Triple(p, start, start + 1)
            }
        }.sortedBy { it.second }
        .map { (p, start, end) ->
            val free = ends.indexOfFirst { it < start }
            val lane = if (free >= 0) free else ends.size.also { ends += end }
            ends[lane] = end
            Slot(p, start, end, lane)
        }
}

@Composable
private fun Lanes(
    year: Int,
    phases: List<Phase>,
    face: (Artist) -> Art?,
    modifier: Modifier,
) {
    val list = remember(year, phases) { slots(year, phases) }
    Layout({ list.forEach { Pill(it.p, face) } }, modifier) { all, c ->
        val gap = Space.s.roundToPx()
        val col = (c.maxWidth - gap * 11) / 12
        val placed =
            all.mapIndexed { i, m ->
                m.measure(Constraints.fixedWidth(col * (list[i].end - list[i].start + 1) + gap * (list[i].end - list[i].start)))
            }
        val h = placed.maxOfOrNull { it.height } ?: 0
        val lanes = (list.maxOfOrNull { it.lane } ?: -1) + 1
        layout(c.maxWidth, (lanes * h + (lanes - 1) * gap).coerceAtLeast(0)) {
            placed.forEachIndexed { i, p -> p.place(list[i].start * (col + gap), list[i].lane * (h + gap)) }
        }
    }
}

@Composable
private fun Pill(
    p: Phase,
    face: (Artist) -> Art?,
) {
    val nav = LocalNav.current
    val arts = p.artists.take(2).mapNotNull(face)
    val title = p.genre?.replaceFirstChar { it.uppercase() } ?: p.artists.firstOrNull()?.name.orEmpty()
    Block({ nav.go(Key.Phase(p.from.toString())) }, Modifier.heightIn(min = 44.dp), CircleShape, back = { Clear() }) {
        Row(
            Modifier
                .padding(start = if (arts.isEmpty()) Space.m else Space.xs, end = Space.m, top = Space.xs, bottom = Space.xs)
                .heightIn(min = 36.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            if (arts.isNotEmpty()) Faces(arts, 24.dp, Kit.c.bg)
            T(title, style = tag)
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
