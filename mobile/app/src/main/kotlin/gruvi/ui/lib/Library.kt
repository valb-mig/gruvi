package gruvi.ui.lib

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.event.Ctx.From
import gruvi.lib.Playlist
import gruvi.track.Album
import gruvi.track.Artist
import gruvi.track.Track
import gruvi.track.acts
import gruvi.track.covers
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.Find
import gruvi.ui.common.Hero
import gruvi.ui.common.Plays
import gruvi.ui.common.Top
import gruvi.ui.common.count
import gruvi.ui.common.faces
import gruvi.ui.home.huge
import gruvi.ui.kit.Action
import gruvi.ui.kit.Backdrop
import gruvi.ui.kit.Bare
import gruvi.ui.kit.Bleed
import gruvi.ui.kit.Block
import gruvi.ui.kit.Bones
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Card
import gruvi.ui.kit.Dash
import gruvi.ui.kit.Edge
import gruvi.ui.kit.Faces
import gruvi.ui.kit.Field
import gruvi.ui.kit.Halo
import gruvi.ui.kit.Header
import gruvi.ui.kit.Hollow
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Shelf
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.glass
import gruvi.ui.kit.span
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

private val TILE = 150.dp
private val shape = RoundedCornerShape(Radius.xl)

private val name
    @Composable get() = Kit.t.strong.copy(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)

private val small
    @Composable get() = Kit.t.sub.copy(fontSize = 13.sp, lineHeight = 18.sp)

@UnstableApi
@Composable
fun Library() {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val sheets = LocalSheets.current
    val all by remember { combine(g.lib.lists(), g.lib.albums(), g.lib.artists(), g.lib.likes(), ::Stock) }.collectAsState(null)
    val last by remember { g.lib.last() }.collectAsState(null)
    val lists = all?.lists.orEmpty()
    val albums = all?.albums.orEmpty()
    val artists = all?.artists.orEmpty()
    val likes = all?.likes.orEmpty()
    val bare = all?.let { it.lists.isEmpty() && it.albums.isEmpty() && it.artists.isEmpty() && it.likes.isEmpty() } == true
    val top = lists.firstOrNull { it.id == last } ?: lists.firstOrNull()
    val rest = lists.filter { it.id != top?.id }
    val sum =
        listOfNotNull(
            lists.size.takeIf { it > 0 }?.let { count(R.plurals.lists, it) },
            albums.size.takeIf { it > 0 }?.let { count(R.plurals.albums, it) },
            artists.size.takeIf { it > 0 }?.let { count(R.plurals.artists, it) },
        ).joinToString(" · ")
    Box(Modifier.fillMaxSize()) {
        Backdrop(top?.art ?: likes.firstOrNull()?.art, Kit.c.bg, Modifier.fillMaxWidth().height(460.dp))
        LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad, verticalArrangement = Arrangement.spacedBy(Space.m)) {
            item { Top(back = false) }
            item { Hero(stringResource(R.string.library), sum.ifEmpty { null }, style = huge) }
            if (bare) {
                item {
                    Hollow(Bare.Library, Bones.Library, stringResource(R.string.lib_empty), stringResource(R.string.lib_empty_sub)) {
                        Find()
                        Action(stringResource(R.string.new_list), { sheets.open { Make() } }, icon = Icons.Plus)
                    }
                }
                return@LazyColumn
            }
            if (all == null) return@LazyColumn
            top?.let { p -> item { Spot(p) } }
            item {
                Row(
                    Modifier.padding(horizontal = Space.l).fillMaxWidth().height(152.dp),
                    horizontalArrangement = Arrangement.spacedBy(Space.m),
                ) {
                    Liked(likes, Modifier.weight(1f).fillMaxHeight())
                    Blank(Modifier.weight(1f).fillMaxHeight())
                }
            }
            if (rest.isNotEmpty()) {
                item {
                    Column {
                        Header(stringResource(R.string.yours))
                        Grid(rest) { p, size ->
                            val sub = "${count(R.plurals.songs, p.size)} · ${span(p.ms)}"
                            Card(p.art, p.name, sub, { nav.go(Key.Playlist(p.id.v, p.name)) }, size = size)
                        }
                    }
                }
            }
            if (artists.isNotEmpty()) {
                item {
                    Shelf(stringResource(R.string.followed)) {
                        items(artists, key = { it.id!!.v }) { a ->
                            Card(a.art, a.name, null, { nav.go(Key.Artist(a.id!!.v, a.name)) }, size = 112.dp, circle = true)
                        }
                    }
                }
            }
            if (albums.isNotEmpty()) {
                item {
                    Shelf(stringResource(R.string.albums)) {
                        items(albums, key = { it.id!!.v }) { a ->
                            Card(a.art, a.title, a.artists.joinToString { it.name }, { nav.go(Key.Album(a.id!!.v, a.title)) })
                        }
                    }
                }
            }
        }
    }
}

private class Stock(
    val lists: List<Playlist>,
    val albums: List<Album>,
    val artists: List<Artist>,
    val likes: List<Track>,
)

@UnstableApi
@Composable
private fun Spot(p: Playlist) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val songs by remember(p.id) { g.lib.list(p.id) }.collectAsState(emptyList())
    val who = faces(songs, From.Playlist).take(3)
    val acts = remember(songs) { songs.acts(2) }
    val by = acts.firstOrNull()?.first?.name?.let { if (acts.size > 1) stringResource(R.string.based_more, it) else it }
    val facts = listOfNotNull(by, count(R.plurals.songs, p.size), span(p.ms)).joinToString(" · ")
    Block({ nav.go(Key.Playlist(p.id.v, p.name)) }, Modifier.padding(horizontal = Space.l).fillMaxWidth(), back = {
        Box(Modifier.matchParentSize().background(Kit.c.bg))
        Bleed(p.art, Kit.c.bg, Modifier.matchParentSize())
        Edge(Kit.c.line, shape)
    }) {
        Column(
            Modifier.padding(start = Space.l, end = Space.l, top = 140.dp, bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            T(stringResource(R.string.heard), style = small.copy(fontWeight = FontWeight.SemiBold), color = Kit.c.sub)
            T(p.name, style = huge, lines = 2)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                if (who.isNotEmpty()) Faces(who.map { it.art }, 28.dp, Kit.c.bg)
                T(facts, style = small, color = Kit.c.sub, lines = 2)
            }
            if (songs.isNotEmpty()) {
                Plays(
                    { g.deck.play(songs, 0, From.Playlist) },
                    { g.deck.play(songs, 0, From.Playlist, shuffle = true) },
                    Modifier.padding(top = Space.xs),
                )
            }
        }
    }
}

@UnstableApi
@Composable
private fun Liked(
    list: List<Track>,
    modifier: Modifier,
) {
    val nav = LocalNav.current
    val who = faces(list, From.Likes).take(3)
    val sub = if (list.isEmpty()) stringResource(R.string.likes_empty) else count(R.plurals.songs, list.size)
    Block({ nav.tab(Key.Likes) }, modifier, back = { Halo(list.covers(3), Modifier.matchParentSize()) }) {
        Column(Modifier.padding(Space.m), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            T(stringResource(R.string.likes), style = name)
            T(sub, style = small, color = Kit.c.sub, lines = 2)
            if (who.isNotEmpty()) Faces(who.map { it.art }, 24.dp, Kit.c.bg, Modifier.padding(top = Space.s))
        }
    }
}

@UnstableApi
@Composable
private fun Blank(modifier: Modifier) {
    val sheets = LocalSheets.current
    val open = { sheets.open { Make() } }
    Block(open, modifier, back = { Dash() }) {
        Btn(Icons.Plus, open, Modifier.align(Alignment.TopStart).padding(Space.m), 40.dp, 20.dp, bg = glass)
        Column(Modifier.align(Alignment.BottomStart).padding(Space.m), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            T(stringResource(R.string.new_list), style = name)
            T(stringResource(R.string.new_list_sub), style = small, color = Kit.c.sub, lines = 2)
        }
    }
}

@Composable
private fun <T> Grid(
    list: List<T>,
    cell: @Composable (T, Dp) -> Unit,
) {
    val gap = Space.l
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = Space.l)) {
        val cols = ((maxWidth + gap) / (TILE + gap)).toInt().coerceAtLeast(2)
        val size = (maxWidth - gap * (cols - 1)) / cols
        Column(verticalArrangement = Arrangement.spacedBy(Space.l)) {
            list.chunked(cols).forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) { line.forEach { cell(it, size) } }
            }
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
