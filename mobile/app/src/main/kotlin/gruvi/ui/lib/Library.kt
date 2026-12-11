package gruvi.ui.lib

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.Face
import gruvi.ui.common.Poster
import gruvi.ui.common.Top
import gruvi.ui.common.count
import gruvi.ui.kit.Action
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Field
import gruvi.ui.kit.Header
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Line
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.span
import kotlinx.coroutines.launch

@UnstableApi
@Composable
fun Library() {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val sheets = LocalSheets.current
    val lists by remember { g.lib.lists() }.collectAsState(emptyList())
    val albums by remember { g.lib.albums() }.collectAsState(emptyList())
    val artists by remember { g.lib.artists() }.collectAsState(emptyList())
    val facts =
        listOfNotNull(
            lists.size.takeIf { it > 0 }?.let { count(R.plurals.lists, it) },
            albums.size.takeIf { it > 0 }?.let { count(R.plurals.albums, it) },
            artists.size.takeIf { it > 0 }?.let { count(R.plurals.artists, it) },
        ).joinToString(" · ")
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
        item {
            Poster(
                stringResource(R.string.library),
                albums.firstNotNullOfOrNull { it.art } ?: artists.firstNotNullOfOrNull { it.art } ?: lists.firstNotNullOfOrNull { it.art },
                facts,
                { Top(back = false) },
                faces = artists.take(4).map { a -> Face(a.art) { nav.go(Key.Artist(a.id!!.v, a.name)) } },
                actions = {
                    Row(Modifier.padding(top = Space.s)) {
                        Action(stringResource(R.string.new_list), { sheets.open { Make() } }, icon = Icons.Plus)
                    }
                },
            )
        }
        if (lists.isNotEmpty()) item { Header(stringResource(R.string.lists), aside = "${lists.size}") }
        items(lists, key = { "l${it.id.v}" }) { p ->
            Line(p.name, "${count(R.plurals.songs, p.size)} · ${span(p.ms)}", {
                nav.go(Key.Playlist(p.id.v, p.name))
            }, art = p.art)
        }
        if (albums.isNotEmpty()) item { Header(stringResource(R.string.albums), aside = "${albums.size}") }
        items(albums, key = { "a${it.id!!.v}" }) { a ->
            Line(a.title, a.artists.joinToString { it.name }, { nav.go(Key.Album(a.id!!.v, a.title)) }, art = a.art)
        }
        if (artists.isNotEmpty()) item { Header(stringResource(R.string.artists), aside = "${artists.size}") }
        items(artists, key = { "r${it.id!!.v}" }) { a ->
            Line(a.name, null, { nav.go(Key.Artist(a.id!!.v, a.name)) }, art = a.art, circle = true)
        }
    }
}

@UnstableApi
@Composable
fun Make(seed: String = "", done: (String) -> Unit = {}) {
    val g = LocalGraph.current
    val sheets = LocalSheets.current
    var name by remember { mutableStateOf(seed) }
    val go = {
        val n = name.trim()
        if (n.isNotEmpty()) {
            if (seed.isEmpty()) g.bg.launch { g.lib.make(n) } else done(n)
            sheets.close()
        }
    }
    Column(Modifier.padding(bottom = Space.l)) {
        T(
            stringResource(if (seed.isEmpty()) R.string.new_list else R.string.rename),
            Modifier.padding(horizontal = Space.xl, vertical = Space.m),
            style = Kit.t.head,
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            Field(
                name,
                { name = it },
                stringResource(R.string.list_name),
                Modifier.weight(1f),
                icon = false,
                onDone = go,
            )
            Btn(Icons.Check, go, bg = Kit.c.raised)
        }
    }
}
