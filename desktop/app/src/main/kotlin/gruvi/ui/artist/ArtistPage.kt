package gruvi.ui.artist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import gruvi.catalog.only
import gruvi.catalog.within
import gruvi.event.Ctx.From
import gruvi.track.Album
import gruvi.track.Artist
import gruvi.track.Track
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
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Field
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
import gruvi.ui.kit.Wide
import gruvi.ui.mix.Less
import gruvi.ui.res.R
import gruvi.ui.res.albums
import gruvi.ui.res.fans
import gruvi.ui.res.faves
import gruvi.ui.res.follow
import gruvi.ui.res.following
import gruvi.ui.res.no_results
import gruvi.ui.res.search_in
import gruvi.ui.res.singles
import gruvi.ui.res.top_songs
import gruvi.ui.res.videos
import gruvi.util.soft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun ArtistPage(k: Key.Artist) {
    val g = LocalGraph.current
    var retry by remember { mutableIntStateOf(0) }
    val res by load(k.id, retry) {
        coroutineScope {
            val faves = async(Dispatchers.Default) { soft { g.faves.of(Artist.Id(k.id)) }.orEmpty() }
            g.catalog.artist(Artist.Id(k.id)) to faves.await()
        }
    }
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
        is Res.Ok -> Body(r.v.first, r.v.second)
    }
}

@Composable
private fun Body(
    p: Artist.Page,
    faves: List<Track>,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val on = current()
    val id = p.artist.id!!
    val sheets = LocalSheets.current
    val follows by remember(id) { g.lib.follows(id) }.collectAsState(false)
    var q by rememberSaveable(id) { mutableStateOf("") }
    val remote by produceState<List<Track>?>(emptyList(), q) {
        value = null
        if (q.isBlank()) return@produceState
        delay(400)
        value = soft { g.catalog.within(p.artist, q.trim()) }.orEmpty()
    }
    val albums = stringResource(R.string.albums)
    val singles = stringResource(R.string.singles)
    val liked = stringResource(R.string.faves)
    val popular = stringResource(R.string.top_songs)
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
            Plays(
                { g.deck.play(p.top.ifEmpty { p.videos }, 0, From.Artist) },
                { g.deck.play(p.top.ifEmpty { p.videos }, 0, From.Artist, shuffle = true) },
                Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.m),
            ) {
                Action(
                    stringResource(if (follows) R.string.following else R.string.follow),
                    { g.bg.launch { g.lib.follow(p.artist, !follows) } },
                    icon = if (follows) Icons.Check else Icons.Plus,
                )
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    Field(
                        q,
                        { q = it },
                        stringResource(R.string.search_in, p.artist.name),
                        Modifier.widthIn(max = 360.dp).fillMaxWidth().height(40.dp).clip(RoundedCornerShape(50)),
                    )
                }
            }
        }
        if (q.isNotBlank()) {
            val local = p.only(q)
            val found = (local.top + local.videos + remote.orEmpty()).distinctBy { it.id }
            val none = found.isEmpty() && local.albums.isEmpty() && local.singles.isEmpty()
            item(key = "found") {
                Column {
                    found.forEachIndexed { i, t -> TrackLine(t, From.Artist, t.id.v == on, { g.deck.play(found, i, From.Artist) }) }
                    if (remote == null) {
                        Busy()
                    } else if (none) {
                        Empty(Icons.Search, stringResource(R.string.no_results), q)
                    }
                }
            }
            discs(albums, local.albums + local.singles, "f") { nav.go(Key.Album(it.id!!.v, it.title)) }
            return@LazyColumn
        }
        songs(liked, faves, on, "faves")
        songs(popular, p.top, on, "top")
        if (p.videos.isNotEmpty()) {
            item(key = "videos") {
                Shelf(stringResource(R.string.videos)) {
                    itemsIndexed(p.videos, key = { _, t -> "v${t.id.v}" }) { i, t ->
                        Wide(t.art, t.title, null, { g.deck.play(p.videos, i, From.Artist) }, 260.dp)
                    }
                }
            }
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

private fun LazyListScope.songs(
    title: String,
    list: List<Track>,
    on: String?,
    tag: String,
) {
    if (list.isEmpty()) return
    item(key = tag) {
        val g = LocalGraph.current
        Column {
            Header(title)
            list.forEachIndexed { i, t -> TrackLine(t, From.Artist, t.id.v == on, { g.deck.play(list, i, From.Artist) }) }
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
