package gruvi.tv.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import gruvi.catalog.Catalog
import gruvi.event.Ctx.From
import gruvi.event.Event
import gruvi.source.Fmt
import gruvi.taste.History
import gruvi.track.Sleeve
import gruvi.track.Track
import gruvi.tv.R
import gruvi.tv.ui.kit.Action
import gruvi.tv.ui.kit.Card
import gruvi.tv.ui.kit.Icons
import gruvi.tv.ui.kit.Kit
import gruvi.tv.ui.kit.Shelf
import gruvi.tv.ui.kit.Space
import gruvi.tv.ui.kit.T
import gruvi.tv.ui.kit.clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val day = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR"))
private const val MANY = 20
private val heard = setOf(Event.Kind.Full, Event.Kind.Part)

private data class Past(
    val n: Int,
    val first: LocalDate?,
)

@UnstableApi
@Composable
fun About(t: Track) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val live by g.line.playing.collectAsState()
    val on = live?.takeIf { it.track.id == t.id }
    val lead = t.artists.firstOrNull { it.id != null }
    val sleeve = load("${t.id.v}/${on?.src?.id?.v}") { g.catalog.sleeve(setOfNotNull(t.id, on?.src?.id)) }.value()
    val past = load(t.id.v) { g.history.past(t.id) }.value()
    val near = load(t.id.v) { g.catalog.radio(t.id).filter { it.id != t.id }.take(MANY) }.value().orEmpty()
    val more = load(t.id.v) { lead?.id?.let { g.catalog.artist(it).top.filter { x -> x.id != t.id } }.orEmpty() }.value().orEmpty()
    val album = t.album
    val facts =
        listOf(
            stringResource(R.string.fact_album) to album?.title,
            stringResource(R.string.fact_out) to (sleeve?.out?.format(day) ?: (sleeve?.year ?: album?.year)?.toString()),
            stringResource(R.string.fact_writers) to sleeve?.writers?.joinToString(),
            stringResource(R.string.fact_producers) to sleeve?.producers?.joinToString(),
            stringResource(R.string.fact_label) to sleeve?.label,
            stringResource(R.string.fact_len) to t.ms?.let(::clock),
            stringResource(R.string.fact_source) to on?.let { l -> "${label(l.src.kind)} · ${label(l.stream.fmt)}" },
            stringResource(R.string.fact_heard) to past?.let { told(it) },
        ).mapNotNull { (k, v) -> v?.takeIf { it.isNotBlank() }?.let { k to it } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Space.xxl)) {
        item(key = "links") {
            LazyRow(
                Modifier.focusRestorer(),
                contentPadding = PaddingValues(Space.s),
                horizontalArrangement = Arrangement.spacedBy(Space.s),
            ) {
                items(t.artists.filter { it.id != null }.take(3), key = { it.id!!.v }) { a ->
                    Action(a.name, { nav.go(Key.Artist(a.id!!.v, a.name)) }, icon = Icons.User)
                }
                album?.id?.let { id ->
                    item(key = "album") {
                        Action(stringResource(R.string.see_album), { nav.go(Key.Album(id.v, album.title)) }, icon = Icons.Disc)
                    }
                }
            }
        }
        item(key = "facts") {
            Column(Modifier.padding(Space.m), verticalArrangement = Arrangement.spacedBy(Space.m)) {
                facts.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
                        pair.forEach { (k, v) -> Fact(k, v, Modifier.weight(1f)) }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        if (more.isNotEmpty() && lead != null) item(key = "more") { Strip(stringResource(R.string.more_of, lead.name), more, From.Artist) }
        if (near.isNotEmpty()) item(key = "near") { Strip(stringResource(R.string.near), near, From.Radio) }
    }
}

private fun <T> Load<T>.value(): T? = (this as? Load.Done)?.v

private suspend fun Catalog.sleeve(ids: Set<Track.Id>): Sleeve = ids.firstNotNullOfOrNull { notes(it)?.let(Sleeve::of) } ?: Sleeve()

private suspend fun History.past(id: Track.Id): Past {
    val list = events(0).filter { it.track?.id == id && it.kind in heard }
    return Past(list.size, list.minOfOrNull { it.at }?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() })
}

@Composable
private fun told(p: Past): String {
    val since = p.first ?: return stringResource(R.string.heard_first)
    return pluralStringResource(R.plurals.heard, p.n, p.n, since.format(day))
}

@Composable
private fun label(k: Track.Kind): String =
    stringResource(
        when (k) {
            Track.Kind.Topic -> R.string.kind_topic
            Track.Kind.Clip -> R.string.kind_clip
            Track.Kind.Upload -> R.string.kind_upload
            Track.Kind.Live -> R.string.kind_live
            Track.Kind.Other -> R.string.kind_other
        },
    )

private fun label(f: Fmt): String {
    val codec =
        when (f.codec) {
            Fmt.Codec.Opus -> "Opus"
            Fmt.Codec.Aac -> "AAC"
            Fmt.Codec.Other -> null
        }
    return listOfNotNull(codec, "${f.kbps} kbps").joinToString(" ")
}

@Composable
private fun Fact(
    name: String,
    text: String,
    modifier: Modifier,
) {
    Column(modifier) {
        T(name, style = Kit.t.sub, color = Kit.c.text.copy(alpha = 0.55f))
        T(text, style = Kit.t.strong, lines = 3)
    }
}

@UnstableApi
@Composable
private fun Strip(
    title: String,
    list: List<Track>,
    from: From,
) {
    val g = LocalGraph.current
    val menu = LocalMenu.current
    Shelf(title, inset = Space.xs) {
        itemsIndexed(list, key = { i, x -> "$i${x.id.v}" }) { i, x ->
            Card(x.art, x.title, x.by, { g.deck.play(list, i, from) }, size = 96.dp, onHold = { menu(x) })
        }
    }
}
