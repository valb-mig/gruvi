package gruvi.ui.lib

import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gruvi.event.Ctx.From
import gruvi.lib.Playlist
import gruvi.track.Album
import gruvi.track.Art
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
import gruvi.ui.common.count
import gruvi.ui.common.photos
import gruvi.ui.home.huge
import gruvi.ui.kit.Action
import gruvi.ui.kit.Backdrop
import gruvi.ui.kit.Bare
import gruvi.ui.kit.Bleed
import gruvi.ui.kit.Block
import gruvi.ui.kit.Bones
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Card
import gruvi.ui.kit.Cover
import gruvi.ui.kit.Dash
import gruvi.ui.kit.Edge
import gruvi.ui.kit.Fab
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
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.Tile
import gruvi.ui.kit.glass
import gruvi.ui.kit.reveal
import gruvi.ui.kit.shown
import gruvi.ui.kit.span
import gruvi.ui.res.R
import gruvi.ui.res.albums
import gruvi.ui.res.artists
import gruvi.ui.res.based_more
import gruvi.ui.res.followed
import gruvi.ui.res.heard
import gruvi.ui.res.lib_empty
import gruvi.ui.res.lib_empty_sub
import gruvi.ui.res.library
import gruvi.ui.res.likes
import gruvi.ui.res.likes_empty
import gruvi.ui.res.list_name
import gruvi.ui.res.lists
import gruvi.ui.res.new_list
import gruvi.ui.res.new_list_sub
import gruvi.ui.res.rename
import gruvi.ui.res.songs
import gruvi.ui.res.yours
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private val TILE = 176.dp
private val FACE = 140.dp
private val STAGE = 380.dp
private val shape = RoundedCornerShape(Radius.xl)

private val name
    @Composable get() = Kit.t.strong.copy(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)

private val small
    @Composable get() = Kit.t.sub.copy(fontSize = 13.sp, lineHeight = 18.sp)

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
        listOf(R.plurals.lists to lists.size, R.plurals.albums to albums.size, R.plurals.artists to artists.size)
            .filter { it.second > 0 }
            .map { (id, n) -> count(id, n) }
    Box(Modifier.fillMaxSize().background(Kit.c.bg)) {
        Backdrop(top?.art ?: likes.firstOrNull()?.art, Kit.c.bg, Modifier.fillMaxWidth().height(460.dp))
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = Space.xl, bottom = Pad.calculateBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(Space.xl),
        ) {
            item { Hero(stringResource(R.string.library), sum.joinToString(" · ").ifEmpty { null }, style = huge) }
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
            item { Stage(top, likes) }
            if (rest.isNotEmpty()) {
                item {
                    Grid(rest, TILE, head = { Header(stringResource(R.string.yours)) }) { p, size -> Entry(p, size) }
                }
            }
            if (artists.isNotEmpty()) item { People(artists) }
            if (albums.isNotEmpty()) {
                item {
                    Grid(albums, TILE, head = { Header(stringResource(R.string.albums)) }) { a, size ->
                        val sub = listOfNotNull(a.artists.joinToString { it.name }.ifEmpty { null }, a.year?.toString()).joinToString(" · ")
                        Card(a.art, a.title, sub.ifEmpty { null }, { a.id?.let { nav.go(Key.Album(it.v, a.title)) } }, size = size)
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

@Composable
private fun people(list: List<Track>): List<Pair<Artist, Art?>> {
    val acts = remember(list) { list.acts() }
    val who = photos(acts.map { it.first })
    return acts.mapIndexed { i, (a, songs) -> a to (who[i].art ?: songs.firstNotNullOfOrNull { it.art }) }
}

@Composable
private fun Stage(
    top: Playlist?,
    likes: List<Track>,
) {
    Row(
        Modifier.padding(horizontal = Space.l).fillMaxWidth().height(STAGE),
        horizontalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        if (top != null) Spot(top, Modifier.weight(1.7f).fillMaxHeight()) else Liked(likes, Modifier.weight(1.7f).fillMaxHeight())
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Space.l)) {
            if (top != null) Liked(likes, Modifier.weight(1f).fillMaxWidth())
            Blank(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

@Composable
private fun Spot(
    p: Playlist,
    modifier: Modifier,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val songs by remember(p.id) { g.lib.list(p.id) }.collectAsState(emptyList())
    val who = people(songs).take(3)
    val by = who.firstOrNull()?.first?.name?.let { if (who.size > 1) stringResource(R.string.based_more, it) else it }
    val facts = listOfNotNull(by, count(R.plurals.songs, p.size), span(p.ms)).joinToString(" · ")
    Block({ nav.go(Key.Playlist(p.id.v, p.name)) }, modifier, back = {
        Box(Modifier.matchParentSize().background(Kit.c.bg))
        Bleed(p.art, Kit.c.bg, Modifier.matchParentSize(), part = 0.6f)
        Edge(Kit.c.line, shape)
    }) {
        Column(
            Modifier.align(Alignment.BottomStart).fillMaxWidth(0.66f).padding(Space.xl),
            verticalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            T(stringResource(R.string.heard), style = small.copy(fontWeight = FontWeight.SemiBold), color = Kit.c.sub)
            T(p.name, style = huge.copy(fontSize = 56.sp, lineHeight = 60.sp, letterSpacing = (-1.4).sp), lines = 2)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                if (who.isNotEmpty()) Faces(who.map { it.second }, 32.dp, Kit.c.bg)
                T(facts, style = Kit.t.body, color = Kit.c.sub)
            }
            if (songs.isNotEmpty()) {
                Plays(
                    { g.deck.play(songs, 0, From.Playlist) },
                    { g.deck.play(songs, 0, From.Playlist, shuffle = true) },
                    Modifier.padding(top = Space.s),
                )
            }
        }
    }
}

@Composable
private fun Liked(
    list: List<Track>,
    modifier: Modifier,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val src = remember { MutableInteractionSource() }
    val shown = src.shown()
    val faces = people(list).map { it.second }
    val sub = if (list.isEmpty()) {
        stringResource(R.string.likes_empty)
    } else {
        "${count(R.plurals.songs, list.size)} · ${span(
            list.sumOf {
                it.ms ?: 0
            },
        )}"
    }
    Block({ nav.go(Key.Likes) }, modifier.hoverable(src), back = { Halo(list.covers(3), false, Modifier.matchParentSize()) }) {
        Column(Modifier.padding(Space.l), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            T(stringResource(R.string.likes), style = name)
            T(sub, style = small, color = Kit.c.sub, lines = 2)
            if (faces.isNotEmpty()) Faces(faces, 28.dp, Kit.c.bg, Modifier.padding(top = Space.s))
        }
        if (list.isNotEmpty()) {
            Fab(
                Icons.PlayFill,
                { g.deck.play(list, 0, From.Likes) },
                Modifier.align(Alignment.BottomEnd).padding(Space.l).reveal(shown),
                size = 36.dp,
            )
        }
    }
}

@Composable
private fun Blank(modifier: Modifier) {
    val sheets = LocalSheets.current
    val open = { sheets.open { Make() } }
    Block(open, modifier, back = { Dash() }) {
        Btn(Icons.Plus, open, Modifier.align(Alignment.TopStart).padding(Space.l), 44.dp, 20.dp, bg = glass)
        Column(Modifier.align(Alignment.BottomStart).padding(Space.l), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            T(stringResource(R.string.new_list), style = name)
            T(stringResource(R.string.new_list_sub), style = small, color = Kit.c.sub)
        }
    }
}

@Composable
private fun Entry(
    p: Playlist,
    size: Dp,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val src = remember { MutableInteractionSource() }
    val shown = src.shown()
    Tile(p.name, "${count(R.plurals.songs, p.size)} · ${span(p.ms)}", {
        nav.go(Key.Playlist(p.id.v, p.name))
    }, Modifier.hoverable(src), size) {
        Box {
            Cover(p.art, size, round = Radius.l)
            Fab(
                Icons.PlayFill,
                { g.bg.launch { g.deck.play(g.lib.list(p.id).first(), 0, From.Playlist) } },
                Modifier.align(Alignment.BottomEnd).padding(Space.s).reveal(shown),
                size = 36.dp,
            )
        }
    }
}

@Composable
private fun People(list: List<Artist>) {
    val nav = LocalNav.current
    var all by remember { mutableStateOf(false) }
    Grid(list, FACE, if (all) Int.MAX_VALUE else 1, head = { more ->
        Header(stringResource(R.string.followed), onMore = if (more || all) ({ all = !all }) else null)
    }) { a, size ->
        Card(a.art, a.name, null, { a.id?.let { nav.go(Key.Artist(it.v, a.name)) } }, size = size, circle = true)
    }
}

@Composable
private fun <T> Grid(
    list: List<T>,
    tile: Dp,
    rows: Int = Int.MAX_VALUE,
    head: @Composable (Boolean) -> Unit,
    cell: @Composable (T, Dp) -> Unit,
) {
    val gap = Space.l
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = maxWidth - Space.l * 2
        val cols = ((width + gap) / (tile + gap)).toInt().coerceAtLeast(2)
        val size = (width - gap * (cols - 1)) / cols
        Column {
            head(list.size > cols * rows)
            Column(Modifier.padding(horizontal = Space.l), verticalArrangement = Arrangement.spacedBy(Space.l)) {
                list.chunked(cols).take(rows).forEach { line ->
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) { line.forEach { cell(it, size) } }
                }
            }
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
