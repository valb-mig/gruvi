package gruvi.tv.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.media3.common.util.UnstableApi
import gruvi.event.Ctx.From
import gruvi.tv.R
import gruvi.tv.ui.kit.Action
import gruvi.tv.ui.kit.Card
import gruvi.tv.ui.kit.Icons
import gruvi.tv.ui.kit.Note
import gruvi.tv.ui.kit.Shelf

@UnstableApi
@Composable
fun Library() {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val likes by remember { g.lib.likes() }.collectAsState(null)
    val recent by remember { g.lib.recent(50) }.collectAsState(emptyList())
    val lists by remember { g.lib.lists() }.collectAsState(emptyList())
    val artists by remember { g.lib.artists() }.collectAsState(emptyList())
    val albums by remember { g.lib.albums() }.collectAsState(emptyList())
    val play = songs(From.Recent)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Edge) {
        val l = likes ?: return@LazyColumn
        if (l.isEmpty() && recent.isEmpty() && lists.isEmpty() && artists.isEmpty() && albums.isEmpty()) {
            item {
                Note(Icons.Library, stringResource(R.string.lib_empty), stringResource(R.string.lib_empty_sub)) {
                    Action(stringResource(R.string.search_cta), { nav.tab(Key.Search) }, icon = Icons.Search, main = true)
                }
            }
        }
        if (l.isNotEmpty() || lists.isNotEmpty()) {
            item(key = "lists") {
                Shelf(stringResource(R.string.lists)) {
                    if (l.isNotEmpty()) {
                        item(key = "likes") {
                            Card(l.first().art, stringResource(R.string.likes), "${l.size}", { nav.go(Key.Likes) }, icon = Icons.Heart)
                        }
                    }
                    items(lists, key = { it.id.v }) { p -> Card(p.art, p.name, "${p.size}", { nav.go(Key.Playlist(p.id.v, p.name)) }) }
                }
            }
        }
        if (artists.isNotEmpty()) item(key = "artists") { Shelf(stringResource(R.string.artists)) { faces(artists, nav) } }
        if (albums.isNotEmpty()) item(key = "albums") { Shelf(stringResource(R.string.albums)) { discs(albums, nav) } }
        if (recent.isNotEmpty()) item(key = "recent") { Shelf(stringResource(R.string.recent)) { tracks(recent, play) } }
    }
}
