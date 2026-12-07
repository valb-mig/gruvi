package gruvi.ui.mix

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.event.Ctx.From
import gruvi.mix.Hint
import gruvi.mix.Mix
import gruvi.taste.Moment
import gruvi.track.Artist
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.common.Plays
import gruvi.ui.common.Top
import gruvi.ui.common.TrackLine
import gruvi.ui.common.count
import gruvi.ui.common.current
import gruvi.ui.kit.Action
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Mosaic
import gruvi.ui.kit.Option
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.share.list
import kotlinx.coroutines.launch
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
        Mix.Kind.Style -> m.name?.replaceFirstChar { it.uppercase() } ?: names(m.seeds.map { it.name })
        Mix.Kind.Part -> moment(m.name)
        Mix.Kind.Day -> stringResource(R.string.day)
    }

@Composable
fun sub(m: Mix): String =
    when (m.kind) {
        Mix.Kind.Now -> names(m.seeds.map { it.name })
        Mix.Kind.Shows -> stringResource(R.string.shows_sub, names(m.seeds.map { it.name }))
        Mix.Kind.Daily -> names(m.seeds.map { it.name })
        Mix.Kind.Weekly -> stringResource(R.string.weekly_sub, names(m.seeds.map { it.name }))
        Mix.Kind.Fresh -> stringResource(R.string.fresh_sub, names(m.seeds.map { it.name }))
        Mix.Kind.Based -> stringResource(R.string.based_sub)
        Mix.Kind.Repeat -> stringResource(R.string.repeat_sub)
        Mix.Kind.Again -> stringResource(R.string.again_sub)
        Mix.Kind.Duo -> stringResource(R.string.duo_sub, m.name.orEmpty())
        Mix.Kind.Style, Mix.Kind.Part, Mix.Kind.Day -> names(m.seeds.map { it.name })
    }

@Composable
private fun moment(key: String?): String {
    val m = Moment.parse(key) ?: return ""
    val part =
        stringResource(
            when (m.part) {
                Moment.Part.Dawn -> R.string.part_dawn
                Moment.Part.Morning -> R.string.part_morning
                Moment.Part.Afternoon -> R.string.part_afternoon
                Moment.Part.Night -> R.string.part_night
            },
        )
    return part.replaceFirstChar { it.uppercase() }
}

@Composable
fun because(h: Hint): String = stringResource(R.string.because, names(h.because.map { it.name }))

@UnstableApi
@Composable
fun MixPage(k: Key.Mix) {
    val g = LocalGraph.current
    val all by remember { g.mixes.mixes() }.collectAsState(null)
    val on = current()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
        item { Top() }
        val list = all
        if (list == null) {
            item { Busy() }
            return@LazyColumn
        }
        val m = list.firstOrNull { it.id == k.id } ?: return@LazyColumn
        item { Head(m) }
        itemsIndexed(m.items, key = { i, it -> "$i${it.track.id.v}" }) { i, it ->
            val note = it.why?.let { a -> stringResource(R.string.because, a.name) }
            TrackLine(it.track, From.Mix, it.track.id.v == on, { g.deck.play(m.tracks, i, From.Mix) }, note = note)
        }
    }
}

@UnstableApi
@Composable
private fun Head(m: Mix) {
    val g = LocalGraph.current
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Mosaic(m.items.map { it.track.art }, 220.dp)
        T(title(m), Modifier.padding(top = Space.l), style = Kit.t.title)
        T(
            sub(m),
            Modifier.padding(horizontal = Space.xl, vertical = Space.xs),
            style = Kit.t.sub,
            color = Kit.c.sub,
            lines = 2,
            align = TextAlign.Center,
        )
        T(count(R.plurals.songs, m.items.size), style = Kit.t.tiny, color = Kit.c.faint)
        val ctx = LocalContext.current
        val name = "${title(m)} · ${LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM"))}"
        Plays({ g.deck.play(m.tracks, 0, From.Mix) }, { g.deck.play(m.tracks, 0, From.Mix, shuffle = true) }) {
            Action(stringResource(R.string.keep_list), { g.list(ctx, name, m.tracks) }, icon = Icons.ListAdd)
        }
    }
}

@UnstableApi
@Composable
fun Less(a: Artist) {
    val g = LocalGraph.current
    val sheets = LocalSheets.current
    Option(Icons.Close, stringResource(R.string.less_artist), {
        g.bg.launch {
            g.tracker.less(a)
            g.chef.refresh()
        }
        sheets.close()
    }, tone = Kit.c.sub)
}
