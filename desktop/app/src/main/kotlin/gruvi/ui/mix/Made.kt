package gruvi.ui.mix

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import gruvi.event.Ctx.From
import gruvi.mix.Hint
import gruvi.mix.Mix
import gruvi.mix.runs
import gruvi.taste.Moment
import gruvi.track.Art
import gruvi.track.Artist
import gruvi.track.covers
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalShell
import gruvi.ui.common.Plays
import gruvi.ui.common.Poster
import gruvi.ui.common.Stuck
import gruvi.ui.common.Top
import gruvi.ui.common.TrackLine
import gruvi.ui.common.current
import gruvi.ui.common.faces
import gruvi.ui.common.facts
import gruvi.ui.kit.Action
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Cover
import gruvi.ui.kit.Faces
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Option
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Sky
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.res.R
import gruvi.ui.res.again_sub
import gruvi.ui.res.again_title
import gruvi.ui.res.and
import gruvi.ui.res.based_sub
import gruvi.ui.res.based_title
import gruvi.ui.res.because
import gruvi.ui.res.daily
import gruvi.ui.res.day_title
import gruvi.ui.res.duo_sub
import gruvi.ui.res.duo_title
import gruvi.ui.res.fresh_sub
import gruvi.ui.res.fresh_title
import gruvi.ui.res.keep_list
import gruvi.ui.res.kept_name
import gruvi.ui.res.less_artist
import gruvi.ui.res.list_kept
import gruvi.ui.res.mix_label
import gruvi.ui.res.now_title
import gruvi.ui.res.part_afternoon
import gruvi.ui.res.part_dawn
import gruvi.ui.res.part_morning
import gruvi.ui.res.part_night
import gruvi.ui.res.renew_day
import gruvi.ui.res.renew_friday
import gruvi.ui.res.renew_monday
import gruvi.ui.res.repeat_sub
import gruvi.ui.res.repeat_title
import gruvi.ui.res.shows_sub
import gruvi.ui.res.shows_title
import gruvi.ui.res.weekly_sub
import gruvi.ui.res.weekly_title
import gruvi.util.soft
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun names(list: List<String>): String {
    if (list.size < 2) return list.firstOrNull().orEmpty()
    return list.dropLast(1).joinToString(", ") + " " + stringResource(R.string.and) + " " + list.last()
}

@Composable
fun title(m: Mix): String =
    when (m.kind) {
        Mix.Kind.Now -> stringResource(R.string.now_title)
        Mix.Kind.Shows -> stringResource(R.string.shows_title)
        Mix.Kind.Daily ->
            m.name?.replaceFirstChar { it.uppercase() }
                ?: stringResource(R.string.daily, (m.id.removePrefix("daily").toIntOrNull() ?: 0) + 1)
        Mix.Kind.Weekly -> stringResource(R.string.weekly_title)
        Mix.Kind.Fresh -> stringResource(R.string.fresh_title)
        Mix.Kind.Based -> stringResource(R.string.based_title, m.name.orEmpty())
        Mix.Kind.Repeat -> stringResource(R.string.repeat_title)
        Mix.Kind.Again -> stringResource(R.string.again_title)
        Mix.Kind.Duo -> stringResource(R.string.duo_title, m.name.orEmpty())
        Mix.Kind.Style -> m.name?.replaceFirstChar { it.uppercase() }.orEmpty()
        Mix.Kind.Part -> part(m.name)
        Mix.Kind.Day -> stringResource(R.string.day_title)
    }

@Composable
fun sub(m: Mix): String =
    when (m.kind) {
        Mix.Kind.Now, Mix.Kind.Style, Mix.Kind.Part, Mix.Kind.Day -> names(m.seeds.map { it.name })
        Mix.Kind.Shows -> stringResource(R.string.shows_sub, names(m.seeds.map { it.name }))
        Mix.Kind.Daily -> names(m.seeds.map { it.name })
        Mix.Kind.Weekly -> stringResource(R.string.weekly_sub, names(m.seeds.map { it.name }))
        Mix.Kind.Fresh -> stringResource(R.string.fresh_sub, names(m.seeds.map { it.name }))
        Mix.Kind.Based -> stringResource(R.string.based_sub)
        Mix.Kind.Repeat -> stringResource(R.string.repeat_sub)
        Mix.Kind.Again -> stringResource(R.string.again_sub)
        Mix.Kind.Duo -> stringResource(R.string.duo_sub, m.name.orEmpty())
    }

@Composable
private fun part(key: String?): String {
    val m = Moment.parse(key) ?: return ""
    return stringResource(
        when (m.part) {
            Moment.Part.Dawn -> R.string.part_dawn
            Moment.Part.Morning -> R.string.part_morning
            Moment.Part.Afternoon -> R.string.part_afternoon
            Moment.Part.Night -> R.string.part_night
        },
    ).replaceFirstChar { it.uppercase() }
}

private val seeded =
    setOf(Mix.Kind.Now, Mix.Kind.Style, Mix.Kind.Part, Mix.Kind.Day, Mix.Kind.Daily, Mix.Kind.Shows, Mix.Kind.Weekly, Mix.Kind.Fresh)

@Composable
fun Seeds(
    m: Mix,
    size: Dp,
    style: TextStyle,
    lines: Int = 1,
) {
    val arts = if (m.kind in seeded) m.seeds.mapNotNull { it.art }.take(3) else emptyList()
    if (arts.isEmpty()) {
        T(sub(m), style = style, color = Kit.c.sub, lines = lines)
    } else {
        Faces(arts, size, Kit.c.bg, Modifier.padding(top = Space.xs))
    }
}

@Composable
fun because(h: Hint): String = stringResource(R.string.because, names(h.because.map { it.name }))

@Composable
fun MixPage(k: Key.Mix) {
    val g = LocalGraph.current
    val all by remember { g.mixes.mixes() }.collectAsState(null)
    val on = current()
    val state = rememberLazyListState()
    val m = all?.firstOrNull { it.id == k.id }
    Box(Modifier.fillMaxSize().background(Kit.c.bg)) {
        LazyColumn(Modifier.fillMaxSize(), state, contentPadding = Pad) {
            if (m == null) {
                item { Top() }
                if (all == null) item { Busy() }
                return@LazyColumn
            }
            item { Head(m) }
            m.items.runs().forEach { (why, run) ->
                why?.let { a -> item(key = "w${run.first().index}") { Why(a, run.first().value.track.art) } }
                items(run, key = { "${it.index}${it.value.track.id.v}" }) { (i, it) ->
                    TrackLine(it.track, From.Mix, it.track.id.v == on, { g.deck.play(m.tracks, i, From.Mix) }, n = i + 1, cover = true)
                }
            }
        }
        m?.let { Stuck(state, title(it), it.tracks.covers()) { g.deck.play(it.tracks, 0, From.Mix) } }
    }
}

@Composable
private fun Head(m: Mix) {
    val g = LocalGraph.current
    val part = Moment.parse(m.name)?.part
    Poster(
        title(m),
        m.tracks.covers(1).firstOrNull(),
        facts(m.tracks),
        top = { Top() },
        label = label(m),
        sub = sub(m),
        faces = faces(m.tracks, From.Mix),
        icon = {
            when (m.kind) {
                Mix.Kind.Part, Mix.Kind.Day -> Sky(part, it)
                else -> Mark(m, it)
            }
        },
        actions = {
            Plays({
                g.deck.play(m.tracks, 0, From.Mix)
            }, { g.deck.play(m.tracks, 0, From.Mix, shuffle = true) }, Modifier.padding(top = Space.s)) {
                Keep(m)
            }
        },
    )
}

@Composable
private fun label(m: Mix): String {
    val renew =
        when (m.kind) {
            Mix.Kind.Daily -> R.string.renew_day
            Mix.Kind.Weekly -> R.string.renew_monday
            Mix.Kind.Fresh -> R.string.renew_friday
            else -> null
        }
    return listOfNotNull(stringResource(R.string.mix_label), renew?.let { stringResource(it) }).joinToString(" · ")
}

@Composable
private fun Why(
    a: Artist,
    art: Art?,
) {
    Row(
        Modifier.padding(start = Space.l, end = Space.l, top = Space.l, bottom = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Cover(a.art ?: art, 22.dp, circle = true)
        T(
            stringResource(R.string.because, a.name).replaceFirstChar { it.uppercase() },
            style = Kit.t.sub.copy(fontWeight = FontWeight.SemiBold),
            color = Kit.c.sub,
        )
    }
}

@Composable
private fun Keep(m: Mix) {
    val g = LocalGraph.current
    val shell = LocalShell.current
    val name = stringResource(R.string.kept_name, title(m), LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM")))
    Action(stringResource(R.string.keep_list), {
        g.bg.launch { soft { g.list(name, m.tracks) }?.let { shell.note = getString(R.string.list_kept) } }
    }, icon = Icons.ListAdd)
}

@Composable
fun Less(
    a: Artist,
    done: () -> Unit = {},
) {
    val g = LocalGraph.current
    val sheets = LocalSheets.current
    Option(Icons.Close, stringResource(R.string.less_artist), {
        g.bg.launch {
            g.tracker.less(a)
            g.chef.refresh()
            done()
        }
        sheets.close()
    }, tone = Kit.c.sub)
}
