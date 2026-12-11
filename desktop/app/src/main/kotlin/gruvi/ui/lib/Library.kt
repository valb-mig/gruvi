package gruvi.ui.lib

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import gruvi.ui.common.Hero
import gruvi.ui.common.Top
import gruvi.ui.common.count
import gruvi.ui.common.photos
import gruvi.ui.home.huge
import gruvi.ui.kit.Block
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Card
import gruvi.ui.kit.Clear
import gruvi.ui.kit.Cover
import gruvi.ui.kit.Dash
import gruvi.ui.kit.Ease
import gruvi.ui.kit.Fab
import gruvi.ui.kit.Faces
import gruvi.ui.kit.Field
import gruvi.ui.kit.Halo
import gruvi.ui.kit.Header
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Line
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Slate
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.glass
import gruvi.ui.kit.span
import gruvi.ui.res.R
import gruvi.ui.res.albums
import gruvi.ui.res.artists
import gruvi.ui.res.library
import gruvi.ui.res.likes
import gruvi.ui.res.likes_empty
import gruvi.ui.res.list_name
import gruvi.ui.res.lists
import gruvi.ui.res.new_list
import gruvi.ui.res.new_list_sub
import gruvi.ui.res.offline
import gruvi.ui.res.rename
import gruvi.ui.res.saved
import gruvi.ui.res.saved_empty
import gruvi.ui.res.songs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private const val FEW = 6
private val TILE = 128.dp

private val name
    @Composable get() = Kit.t.strong.copy(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)

private val small
    @Composable get() = Kit.t.sub.copy(fontSize = 13.sp, lineHeight = 18.sp)

@Composable
fun Library() {
    val g = LocalGraph.current
    val lists by remember { g.lib.lists() }.collectAsState(emptyList())
    val albums by remember { g.lib.albums() }.collectAsState(emptyList())
    val artists by remember { g.lib.artists() }.collectAsState(emptyList())
    val likes by remember { g.lib.likes() }.collectAsState(emptyList())
    val saved by remember { g.saves.done() }.collectAsState(emptyList())
    val sum =
        listOf(R.plurals.lists to lists.size, R.plurals.albums to albums.size, R.plurals.artists to artists.size)
            .filter { it.second > 0 }
            .map { (id, n) -> count(id, n) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
        item { Top(back = false) }
        item { Hero(stringResource(R.string.library), sum.joinToString(" · ").ifEmpty { null }) }
        item { Bento(likes, saved) }
        if (lists.isNotEmpty()) {
            item { Header(stringResource(R.string.lists), count(R.plurals.lists, lists.size)) }
            items(lists.chunked(3)) { line ->
                Row(Modifier.padding(horizontal = Space.l, vertical = Space.s / 2), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                    line.forEach { Entry(it, Modifier.weight(1f)) }
                    repeat(3 - line.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        if (albums.isNotEmpty() || artists.isNotEmpty()) item { Shelves(albums, artists) }
    }
}

@Composable
private fun Bento(
    likes: List<Track>,
    saved: List<Track>,
) {
    Row(
        Modifier.padding(horizontal = Space.l, vertical = Space.m).fillMaxWidth().height(312.dp),
        horizontalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        Liked(likes, Modifier.weight(2f).fillMaxHeight())
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Space.l)) {
            Offline(saved, Modifier.weight(1f).fillMaxWidth())
            Blank(Modifier.weight(1f).fillMaxWidth())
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
    val acts = remember(list) { list.acts() }
    val who = photos(acts.map { it.first })
    val faces = acts.mapIndexed { i, (_, songs) -> who[i].art ?: songs.firstNotNullOfOrNull { it.art } }
    val sub = if (list.isEmpty()) {
        stringResource(R.string.likes_empty)
    } else {
        "${count(R.plurals.songs, list.size)} · ${span(
            list.sumOf {
                it.ms ?: 0
            },
        )}"
    }
    Block({ nav.go(Key.Likes) }, modifier, back = { Halo(list.covers(3), false, Modifier.matchParentSize()) }) {
        Column(Modifier.fillMaxWidth(0.7f).padding(Space.xl), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            T(stringResource(R.string.likes), style = huge)
            T(sub, style = Kit.t.body, color = Kit.c.sub)
            if (faces.isNotEmpty()) Faces(faces, 44.dp, Kit.c.bg, Modifier.padding(top = Space.m))
        }
        if (list.isNotEmpty()) {
            Fab(Icons.PlayFill, { g.deck.play(list, 0, From.Likes) }, Modifier.align(Alignment.BottomStart).padding(Space.xl), size = 48.dp)
        }
    }
}

@Composable
private fun Offline(
    list: List<Track>,
    modifier: Modifier,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val src = remember { MutableInteractionSource() }
    val hover by src.collectIsHoveredAsState()
    val shown = animateFloatAsState(if (hover) 1f else 0f, tween(200, easing = Ease), label = "offline")
    val sub = if (list.isEmpty()) stringResource(R.string.saved_empty) else count(R.plurals.offline, list.size)
    Block({ nav.go(Key.Saved) }, modifier.hoverable(src), back = { Slate() }) {
        Column(Modifier.padding(Space.l), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            T(stringResource(R.string.saved), style = name)
            T(sub, style = small, color = Kit.c.sub, lines = 2)
        }
        if (list.isNotEmpty()) {
            Fab(
                Icons.PlayFill,
                { g.deck.play(list, 0, From.Saved) },
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(Space.l)
                    .graphicsLayer {
                        alpha = shown.value
                        translationY = (1f - shown.value) * 4.dp.toPx()
                    },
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
    modifier: Modifier,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    Block({ nav.go(Key.Playlist(p.id.v, p.name)) }, modifier, back = { Clear() }) {
        Row(
            Modifier.padding(start = Space.s, end = Space.l, top = Space.s, bottom = Space.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Cover(p.art, 48.dp, round = Radius.s)
            Column(Modifier.weight(1f)) {
                T(p.name, style = name)
                T("${count(R.plurals.songs, p.size)} · ${span(p.ms)}", style = small, color = Kit.c.sub)
            }
            Fab(Icons.PlayFill, { g.bg.launch { g.deck.play(g.lib.list(p.id).first(), 0, From.Playlist) } }, size = 32.dp)
        }
    }
}

@Composable
private fun Shelves(
    albums: List<Album>,
    artists: List<Artist>,
) {
    Row(Modifier.fillMaxWidth().padding(top = Space.m), verticalAlignment = Alignment.Top) {
        if (albums.isNotEmpty()) {
            Column(Modifier.weight(1.7f)) {
                Header(stringResource(R.string.albums), count(R.plurals.albums, albums.size))
                Discs(albums)
            }
        }
        if (artists.isNotEmpty()) {
            Column(Modifier.weight(1f)) {
                People(artists)
            }
        }
    }
}

@Composable
private fun Discs(list: List<Album>) {
    val nav = LocalNav.current
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = Space.l)) {
        val gap = Space.l
        val cols = ((maxWidth + gap) / (TILE + gap)).toInt().coerceAtLeast(2)
        val size = (maxWidth - gap * (cols - 1)) / cols
        Column(verticalArrangement = Arrangement.spacedBy(Space.l)) {
            list.chunked(cols).forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    line.forEach { a ->
                        val sub = listOfNotNull(a.artists.joinToString { it.name }.ifEmpty { null }, a.year?.toString()).joinToString(" · ")
                        Card(a.art, a.title, sub.ifEmpty { null }, { a.id?.let { nav.go(Key.Album(it.v, a.title)) } }, size = size)
                    }
                }
            }
        }
    }
}

@Composable
private fun People(list: List<Artist>) {
    val nav = LocalNav.current
    var all by remember { mutableStateOf(false) }
    val more = list.size > FEW
    Header(stringResource(R.string.artists), count(R.plurals.artists, list.size), onMore = if (more) ({ all = !all }) else null)
    (if (all) list else list.take(FEW)).forEach { a ->
        Line(a.name, null, { a.id?.let { nav.go(Key.Artist(it.v, a.name)) } }, art = a.art, circle = true)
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
