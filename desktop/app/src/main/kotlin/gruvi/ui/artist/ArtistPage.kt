package gruvi.ui.artist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import gruvi.event.Ctx.From
import gruvi.track.Album
import gruvi.track.Artist
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.Oops
import gruvi.ui.common.Plays
import gruvi.ui.common.Res
import gruvi.ui.common.Top
import gruvi.ui.common.TrackLine
import gruvi.ui.common.current
import gruvi.ui.common.load
import gruvi.ui.kit.Action
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Card
import gruvi.ui.kit.Ghost
import gruvi.ui.kit.Header
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Poster
import gruvi.ui.kit.Shelf
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.mix.Less
import gruvi.ui.res.R
import gruvi.ui.res.albums
import gruvi.ui.res.fans
import gruvi.ui.res.follow
import gruvi.ui.res.following
import gruvi.ui.res.singles
import gruvi.ui.res.top_songs
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun ArtistPage(k: Key.Artist) {
    val g = LocalGraph.current
    var retry by remember { mutableIntStateOf(0) }
    val res by load(k.id, retry) { g.catalog.artist(Artist.Id(k.id)) }
    when (val r = res) {
        Res.Wait ->
            LazyColumn {
                item { Top(k.name) }
                item { Busy() }
            }
        is Res.Err ->
            LazyColumn {
                item { Top(k.name) }
                item { Oops(r.e) { retry++ } }
            }
        is Res.Ok -> Body(r.v)
    }
}

@Composable
private fun Body(p: Artist.Page) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val on = current()
    val id = p.artist.id!!
    val sheets = LocalSheets.current
    val follows by remember(id) { g.lib.follows(id) }.collectAsState(false)
    val albums = stringResource(R.string.albums)
    val singles = stringResource(R.string.singles)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
        item {
            Box {
                Poster(p.artist.art, round = 0.dp, ratio = 2.6f)
                Box(
                    Modifier
                        .matchParentSize()
                        .background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Kit.c.bg)),
                )
                Top(trail = { Ghost(Icons.More, { sheets.open { Less(p.artist) } }, tint = Kit.c.text) })
                T(
                    p.artist.name,
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = Space.l, vertical = Space.s),
                    style = Kit.t.big,
                    lines = 2,
                )
            }
        }
        item {
            Plays({ g.deck.play(p.top, 0, From.Artist) }, { g.deck.play(p.top, 0, From.Artist, shuffle = true) }) {
                Action(
                    stringResource(if (follows) R.string.following else R.string.follow),
                    { g.bg.launch { g.lib.follow(p.artist, !follows) } },
                    icon = if (follows) Icons.Check else Icons.Plus,
                )
            }
        }
        if (p.top.isNotEmpty()) item { Header(stringResource(R.string.top_songs)) }
        itemsIndexed(p.top, key = { _, t -> "t${t.id.v}" }) { i, t ->
            TrackLine(t, From.Artist, t.id.v == on, { g.deck.play(p.top, i, From.Artist) })
        }
        discs(albums, p.albums, "a") { nav.go(Key.Album(it.id!!.v, it.title)) }
        discs(singles, p.singles, "s") { nav.go(Key.Album(it.id!!.v, it.title)) }
        if (p.related.isNotEmpty()) {
            item(key = "fans") {
                Shelf(stringResource(R.string.fans)) {
                    items(p.related, key = { it.id!!.v }) { a ->
                        Card(
                            a.art,
                            a.name,
                            null,
                            { nav.go(Key.Artist(a.id!!.v, a.name)) },
                            size = 112.dp,
                            circle = true,
                        )
                    }
                }
            }
        }
    }
}

private fun LazyListScope.discs(
    title: String,
    list: List<Album>,
    tag: String,
    open: (Album) -> Unit,
) {
    if (list.isEmpty()) return
    item(key = tag) {
        Shelf(title) {
            items(list, key = { tag + it.id!!.v }) { a ->
                Card(a.art, a.title, a.year?.toString(), { open(a) })
            }
        }
    }
}
