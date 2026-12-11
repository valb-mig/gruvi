package gruvi.ui.moods

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import gruvi.moods.Phase
import gruvi.moods.Recap
import gruvi.taste.Moment
import gruvi.track.Art
import gruvi.track.Artist
import gruvi.ui.LocalGraph
import gruvi.ui.common.Res
import gruvi.ui.common.count
import gruvi.ui.common.load
import gruvi.ui.kit.Cover
import gruvi.ui.kit.Dot
import gruvi.ui.kit.Halo
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Mosaic
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.logo
import gruvi.ui.mix.names
import gruvi.ui.res.R
import gruvi.ui.res.artist_month
import gruvi.ui.res.change
import gruvi.ui.res.days
import gruvi.ui.res.discoveries
import gruvi.ui.res.first_month
import gruvi.ui.res.label_artist
import gruvi.ui.res.label_hour
import gruvi.ui.res.label_minutes
import gruvi.ui.res.label_song
import gruvi.ui.res.less_than
import gruvi.ui.res.made_with
import gruvi.ui.res.minutes
import gruvi.ui.res.more_than
import gruvi.ui.res.my_phase
import gruvi.ui.res.new_artists
import gruvi.ui.res.part_afternoon
import gruvi.ui.res.part_dawn
import gruvi.ui.res.part_morning
import gruvi.ui.res.part_night
import gruvi.ui.res.rose
import gruvi.ui.res.same_as
import gruvi.ui.res.so_far
import gruvi.ui.res.song_month
import gruvi.ui.res.summary
import gruvi.ui.res.times
import gruvi.ui.res.you_afternoon
import gruvi.ui.res.you_dawn
import gruvi.ui.res.you_listened
import gruvi.ui.res.you_morning
import gruvi.ui.res.you_night
import gruvi.ui.res.your_hour
import gruvi.ui.res.your_month
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private const val CARD = 360f

private val br = Locale.forLanguageTag("pt-BR")

fun month(
    m: Int,
    short: Boolean = false,
): String =
    Month
        .of(m)
        .getDisplayName(if (short) TextStyle.SHORT else TextStyle.FULL, br)
        .trimEnd('.')
        .replaceFirstChar { it.uppercase() }

fun brief(ms: Long): String {
    val m = ms / 60_000
    return if (m >= 60) "${m / 60} h" else "$m min"
}

fun minutes(ms: Long): String = "%,d".format(br, ms / 60_000)

@Composable
fun mins(ms: Long): String = pluralStringResource(R.plurals.minutes, (ms / 60_000).toInt(), minutes(ms))

fun period(p: Phase): String {
    fun d(x: LocalDate) = month(x.monthValue, true).lowercase()
    return when {
        p.from.year == p.to.year && p.from.month == p.to.month -> "${d(p.from)} ${p.from.year}"
        p.from.year == p.to.year -> "${d(p.from)} – ${d(p.to)} ${p.to.year}"
        else -> "${d(p.from)} ${p.from.year} – ${d(p.to)} ${p.to.year}"
    }
}

@Composable
fun you(p: Moment.Part): String =
    stringResource(
        when (p) {
            Moment.Part.Dawn -> R.string.you_dawn
            Moment.Part.Morning -> R.string.you_morning
            Moment.Part.Afternoon -> R.string.you_afternoon
            Moment.Part.Night -> R.string.you_night
        },
    )

@Composable
private fun part(p: Moment.Part): String =
    stringResource(
        when (p) {
            Moment.Part.Dawn -> R.string.part_dawn
            Moment.Part.Morning -> R.string.part_morning
            Moment.Part.Afternoon -> R.string.part_afternoon
            Moment.Part.Night -> R.string.part_night
        },
    )

@Composable
fun Frame(
    layer: GraphicsLayer,
    tag: String,
    arts: List<Art>,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier.aspectRatio(9f / 16f)) {
        CompositionLocalProvider(LocalDensity provides Density(constraints.maxWidth / CARD, 1f)) {
            Box(Modifier.fillMaxSize().shot(layer)) {
                Halo(arts, false, Modifier.matchParentSize())
                Column(Modifier.fillMaxSize().padding(28.dp)) {
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clipToBounds(),
                        verticalArrangement = Arrangement.spacedBy(Space.m),
                        content = content,
                    )
                    Footer(tag)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.Fit(
    max: Dp,
    content: @Composable (Dp) -> Unit,
) {
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .weight(1f, fill = false),
        contentAlignment = Alignment.Center,
    ) { content(min(max, maxHeight)) }
}

@Composable
private fun Footer(tag: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Image(logo, null, Modifier.size(26.dp).clip(RoundedCornerShape(7.dp)))
        T(stringResource(R.string.made_with), style = Kit.t.strong.copy(fontWeight = FontWeight.Bold))
        Spacer(Modifier.weight(1f))
        T(tag, style = Kit.t.tiny, color = Kit.c.sub)
    }
}

@Composable
private fun Kicker(text: String) = T(text, style = label, color = Kit.c.sub)

@Composable
private fun Big(
    text: String,
    size: Int = 44,
    lines: Int = 3,
) = T(
    text,
    style =
    Kit.t.big.copy(
        fontSize = size.sp,
        lineHeight = (size + 2).sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-size / 40f).sp,
    ),
    lines = lines,
)

@Composable
private fun Rank(items: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        items.forEachIndexed { i, (a, b) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                T("${i + 2}", Modifier.width(28.dp), style = Kit.t.strong, color = Kit.c.faint)
                Column(Modifier.weight(1f)) {
                    T(a, style = Kit.t.strong)
                    T(b, style = Kit.t.sub, color = Kit.c.sub)
                }
            }
        }
    }
}

@Composable
private fun Photo(
    a: Artist,
    size: Dp,
) {
    val g = LocalGraph.current
    val art by load(a.id) {
        a.id?.let {
            g.catalog
                .artist(it)
                .artist.art
        }
    }
    Cover((art as? Res.Ok)?.v, size, circle = true)
}

@Composable
fun Slide(
    r: Recap,
    i: Int,
    layer: GraphicsLayer,
    modifier: Modifier = Modifier,
) {
    val tag = "${month(r.month)} ${r.year}"
    val prev = month(if (r.month == 1) 12 else r.month - 1).lowercase()
    Frame(layer, tag, r.songs.take(3).mapNotNull { it.first.art }, modifier) {
        when (i) {
            0 -> {
                Kicker(stringResource(R.string.your_month))
                Big(month(r.month), 56, 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                    T("${r.year}", style = Kit.t.body, color = Kit.c.sub)
                    if (r.live) {
                        Dot(Kit.c.text, 6)
                        T(stringResource(R.string.so_far), style = Kit.t.tiny.copy(fontWeight = FontWeight.SemiBold))
                    }
                }
                Spacer(Modifier.height(Space.l))
                Fit(260.dp) { Mosaic(r.songs.map { it.first.art }, it) }
                Spacer(Modifier.height(Space.l))
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    T(mins(r.ms), style = Kit.t.head.copy(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold))
                    T(count(R.plurals.days, r.days), Modifier.padding(bottom = 3.dp), style = Kit.t.body, color = Kit.c.sub)
                }
            }
            1 -> {
                Kicker(stringResource(R.string.you_listened))
                Spacer(Modifier.height(Space.xl))
                Big(minutes(r.ms), 88, 1)
                T(stringResource(R.string.label_minutes).lowercase(), style = Kit.t.title, color = Kit.c.sub)
                T(count(R.plurals.days, r.days), style = Kit.t.head)
                r.prev?.takeIf { it > 0 }?.let { p ->
                    val d = ((r.ms - p) * 100.0 / p).roundToInt()
                    val text = if (d >= 0) stringResource(R.string.more_than, d, prev) else stringResource(R.string.less_than, -d, prev)
                    T(text, style = Kit.t.strong, color = if (d >= 0) Kit.c.text else Kit.c.sub)
                }
            }
            2 -> {
                Kicker(stringResource(R.string.artist_month))
                r.artists.firstOrNull()?.let { (a, n) ->
                    Fit(220.dp) { Photo(a, it) }
                    Big(a.name, 40, 2)
                    T(count(R.plurals.times, n), style = Kit.t.head, color = Kit.c.sub)
                }
                Rank(r.artists.drop(1).map { (a, n) -> a.name to count(R.plurals.times, n) })
            }
            3 -> {
                Kicker(stringResource(R.string.song_month))
                r.songs.firstOrNull()?.let { (t, n) ->
                    Fit(220.dp) { Cover(t.art, it, round = Radius.l) }
                    Big(t.title, 34, 2)
                    T("${t.by} · ${count(R.plurals.times, n)}", style = Kit.t.head, color = Kit.c.sub)
                }
                Rank(r.songs.drop(1).map { (t, n) -> t.title to "${t.by} · ${count(R.plurals.times, n)}" })
            }
            4 -> {
                Kicker(stringResource(R.string.your_hour))
                val top = r.parts.maxBy { it.value }.key
                Big(you(top), 44, 3)
                Spacer(Modifier.height(Space.l))
                Hours(r.parts, top)
            }
            5 -> {
                Kicker(stringResource(R.string.discoveries))
                Big(count(R.plurals.new_artists, r.news), 44, 3)
                Spacer(Modifier.height(Space.m))
                r.fresh.forEach { a ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                        Photo(a, 64.dp)
                        T(a.name, style = Kit.t.title, lines = 2)
                    }
                }
            }
            6 -> {
                Kicker(stringResource(R.string.change))
                val same = r.same
                if (same == null) {
                    Big(stringResource(R.string.first_month), 40, 3)
                } else {
                    Big("${(same * 100).roundToInt()}%", 96, 1)
                    T(stringResource(R.string.same_as, (same * 100).roundToInt(), prev), style = Kit.t.title, lines = 3)
                }
                r.rise?.let { a ->
                    Spacer(Modifier.height(Space.l))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                        Photo(a, 64.dp)
                        T(stringResource(R.string.rose, a.name), style = Kit.t.head, lines = 2)
                    }
                }
            }
            else -> Sum(r)
        }
    }
}

@Composable
private fun Hours(
    parts: Map<Moment.Part, Double>,
    top: Moment.Part,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(220.dp),
        horizontalArrangement = Arrangement.spacedBy(Space.m),
        verticalAlignment = Alignment.Bottom,
    ) {
        val most = parts.values.maxOrNull()?.takeIf { it > 0 } ?: 1.0
        Moment.Part.entries.forEach { p ->
            val v = parts[p] ?: 0.0
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                T("${(v * 100).roundToInt()}%", style = Kit.t.strong, color = if (p == top) Kit.c.text else Kit.c.sub)
                Box(
                    Modifier
                        .padding(vertical = Space.xs)
                        .fillMaxWidth()
                        .fillMaxHeight((v / most * 0.8).toFloat().coerceAtLeast(0.02f))
                        .clip(RoundedCornerShape(Radius.m))
                        .background(if (p == top) Kit.c.text else Kit.c.line),
                )
                T(part(p), style = Kit.t.tiny, color = Kit.c.sub)
            }
        }
    }
}

@Composable
private fun Sum(r: Recap) {
    Kicker(stringResource(R.string.summary))
    Big("${month(r.month)} ${r.year}", 36, 2)
    Spacer(Modifier.height(Space.s))
    Mosaic(r.songs.map { it.first.art }, 200.dp)
    Spacer(Modifier.height(Space.s))
    Row(horizontalArrangement = Arrangement.spacedBy(Space.l)) {
        Fact(
            stringResource(R.string.label_artist),
            r.artists
                .firstOrNull()
                ?.first
                ?.name
                .orEmpty(),
            Modifier.weight(1f),
        )
        Fact(
            stringResource(R.string.label_song),
            r.songs
                .firstOrNull()
                ?.first
                ?.title
                .orEmpty(),
            Modifier.weight(1f),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Space.l)) {
        Fact(stringResource(R.string.label_minutes), minutes(r.ms), Modifier.weight(1f))
        Fact(stringResource(R.string.label_hour), part(r.parts.maxBy { it.value }.key), Modifier.weight(1f))
    }
}

@Composable
private fun Fact(
    k: String,
    v: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        T(k, style = Kit.t.sub, color = Kit.c.sub)
        T(v, style = Kit.t.head, lines = 2)
    }
}

@Composable
fun PhaseCard(
    p: Phase,
    layer: GraphicsLayer,
    modifier: Modifier = Modifier,
) {
    Frame(layer, period(p), p.songs.take(3).mapNotNull { it.art }, modifier) {
        Kicker(stringResource(R.string.my_phase))
        Big(p.genre?.replaceFirstChar { it.uppercase() } ?: names(p.artists.map { it.name }), 36, 3)
        T(period(p), style = Kit.t.head, color = Kit.c.sub)
        Fit(240.dp) { Mosaic(p.songs.map { it.art }, it) }
        p.songs.take(3).forEach { t ->
            Column {
                T(t.title, style = Kit.t.strong)
                T(t.by, style = Kit.t.sub, color = Kit.c.sub)
            }
        }
        T(mins(p.ms), style = Kit.t.head)
    }
}
