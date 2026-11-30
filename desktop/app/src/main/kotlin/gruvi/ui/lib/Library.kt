package gruvi.ui.lib

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.Hero
import gruvi.ui.common.Top
import gruvi.ui.common.count
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Field
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Header
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Line
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.span
import gruvi.ui.res.R
import gruvi.ui.res.albums
import gruvi.ui.res.artists
import gruvi.ui.res.library
import gruvi.ui.res.list_name
import gruvi.ui.res.lists
import gruvi.ui.res.new_list
import gruvi.ui.res.rename
import gruvi.ui.res.songs
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun Library() {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val sheets = LocalSheets.current
    val lists by remember { g.lib.lists() }.collectAsState(emptyList())
    val albums by remember { g.lib.albums() }.collectAsState(emptyList())
    val artists by remember { g.lib.artists() }.collectAsState(emptyList())
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
        item { Top(back = false) }
        item { Hero(stringResource(R.string.library), null) }
        item { Header(stringResource(R.string.lists), count(R.plurals.lists, lists.size), Icons.Library) }
        item {
            Line(stringResource(R.string.new_list), null, { sheets.open { Make() } }, lead = {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(Radius.s))
                        .background(Kit.c.raised),
                    contentAlignment = Alignment.Center,
                ) { Glyph(Icons.Plus) }
            })
        }
        items(lists, key = { "l${it.id.v}" }) { p ->
            Line(p.name, "${count(R.plurals.songs, p.size)} · ${span(p.ms)}", {
                nav.go(Key.Playlist(p.id.v, p.name))
            }, art = p.art)
        }
        if (albums.isNotEmpty()) {
            item {
                Header(stringResource(R.string.albums), count(R.plurals.albums, albums.size), Icons.Disc)
            }
        }
        items(albums, key = { "a${it.id!!.v}" }) { a ->
            Line(a.title, a.artists.joinToString { it.name }, { nav.go(Key.Album(a.id!!.v, a.title)) }, art = a.art)
        }
        if (artists.isNotEmpty()) {
            item {
                Header(stringResource(R.string.artists), count(R.plurals.artists, artists.size), Icons.User)
            }
        }
        items(artists, key = { "r${it.id!!.v}" }) { a ->
            Line(a.name, null, { nav.go(Key.Artist(a.id!!.v, a.name)) }, art = a.art, circle = true)
        }
    }
}

@Composable
fun Make(
    seed: String = "",
    done: (String) -> Unit = {},
) {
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
