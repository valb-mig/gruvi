package gruvi.tv.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import gruvi.event.Ctx.From
import gruvi.track.Album
import gruvi.track.Artist
import gruvi.track.Track
import gruvi.track.covers
import gruvi.tv.R
import gruvi.tv.ui.kit.Action
import gruvi.tv.ui.kit.Card
import gruvi.tv.ui.kit.Icons
import gruvi.tv.ui.kit.Note
import gruvi.tv.ui.kit.Shelf

val Edge = PaddingValues(top = 16.dp, bottom = 32.dp)

@UnstableApi
@Composable
fun Home() {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val recent by remember { g.lib.recent(20) }.collectAsState(null)
    val mixes by remember { g.mixes.mixes() }.collectAsState(emptyList())
    val hints by remember { g.mixes.hints() }.collectAsState(emptyList())
    val lists by remember { g.lib.lists() }.collectAsState(emptyList())
    val artists by remember { g.lib.artists() }.collectAsState(emptyList())
    val albums by remember { g.lib.albums() }.collectAsState(emptyList())
    val play = songs(From.Recent)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Edge) {
        val r = recent ?: return@LazyColumn
        if (r.isEmpty() && mixes.isEmpty() && lists.isEmpty() && artists.isEmpty() && albums.isEmpty()) {
            item {
                Note(Icons.Music, stringResource(R.string.home_empty), stringResource(R.string.home_empty_sub)) {
                    Action(stringResource(R.string.search_cta), { nav.tab(Key.Search) }, icon = Icons.Search, main = true)
                }
            }
        }
        if (r.isNotEmpty()) item(key = "recent") { Shelf(stringResource(R.string.again)) { tracks(r, play) } }
        if (mixes.isNotEmpty()) {
            item(key = "made") {
                Shelf(stringResource(R.string.made)) {
                    items(mixes, key = { it.id }) { m ->
                        Card(
                            null,
                            title(m),
                            names(m.seeds.map { it.name }),
                            { nav.go(Key.Mix(m.id)) },
                            size = 148.dp,
                            lines = 2,
                            arts = m.tracks.covers(),
                        )
                    }
                }
            }
        }
        if (hints.isNotEmpty()) {
            item(key = "hints") {
                Shelf(stringResource(R.string.hints)) {
                    items(hints.filter { it.artist.id != null }, key = { it.artist.id!!.v }) { h ->
                        val why = stringResource(R.string.because, names(h.because.map { it.name }))
                        Card(h.artist.art, h.artist.name, why, {
                            nav.go(Key.Artist(h.artist.id!!.v, h.artist.name))
                        }, circle = true, icon = Icons.User, lines = 2)
                    }
                }
            }
        }
        if (lists.isNotEmpty()) {
            item(key = "lists") {
                Shelf(stringResource(R.string.lists)) {
                    items(lists, key = { it.id.v }) { p -> Card(p.art, p.name, null, { nav.go(Key.Playlist(p.id.v, p.name)) }) }
                }
            }
        }
        if (artists.isNotEmpty()) item(key = "artists") { Shelf(stringResource(R.string.artists)) { faces(artists, nav) } }
        if (albums.isNotEmpty()) item(key = "albums") { Shelf(stringResource(R.string.albums)) { discs(albums, nav) } }
    }
}

@UnstableApi
@Composable
fun songs(from: From): (List<Track>, Int) -> Unit {
    val g = LocalGraph.current
    val nav = LocalNav.current
    return { list, i ->
        g.deck.play(list, i, from)
        nav.go(Key.Player)
    }
}

fun LazyListScope.tracks(
    list: List<Track>,
    play: (List<Track>, Int) -> Unit,
) = itemsIndexed(list.distinctBy { it.id }, key = { _, t -> t.id.v }) { _, t ->
    val menu = LocalMenu.current
    Card(t.art, t.title, t.by, { play(list, list.indexOf(t)) }, onHold = { menu(t) })
}

fun LazyListScope.faces(
    list: List<Artist>,
    nav: Nav,
) = items(list.filter { it.id != null }.distinctBy { it.id }, key = { it.id!!.v }) { a ->
    Card(a.art, a.name, null, { nav.go(Key.Artist(a.id!!.v, a.name)) }, circle = true, icon = Icons.User)
}

fun LazyListScope.discs(
    list: List<Album>,
    nav: Nav,
) = items(list.filter { it.id != null }.distinctBy { it.id }, key = { it.id!!.v }) { a ->
    val sub = listOfNotNull(a.artists.joinToString { it.name }.ifBlank { null }, a.year?.toString()).joinToString(" · ")
    Card(a.art, a.title, sub, { nav.go(Key.Album(a.id!!.v, a.title)) }, icon = Icons.Disc)
}
