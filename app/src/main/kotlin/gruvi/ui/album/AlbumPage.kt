package gruvi.ui.album

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.event.Ctx.From
import gruvi.track.Album
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.Oops
import gruvi.ui.common.Plays
import gruvi.ui.common.Res
import gruvi.ui.common.Save
import gruvi.ui.common.Top
import gruvi.ui.common.TrackLine
import gruvi.ui.common.count
import gruvi.ui.common.current
import gruvi.ui.common.load
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Cover
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.span
import gruvi.ui.kit.tap
import kotlinx.coroutines.launch

@UnstableApi
@Composable
fun AlbumPage(k: Key.Album) {
    val g = LocalGraph.current
    var retry by remember { mutableIntStateOf(0) }
    val res by load(k.id, retry) { g.catalog.album(Album.Id(k.id)) }
    val on = current()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
        item { Top() }
        when (val r = res) {
            Res.Wait -> item { Busy() }
            is Res.Err -> item { Oops(r.e) { retry++ } }
            is Res.Ok -> body(r.v, on) { i -> g.deck.play(r.v.tracks, i, From.Album) }
        }
    }
}

@UnstableApi
private fun LazyListScope.body(
    p: Album.Page,
    on: String?,
    play: (Int) -> Unit,
) {
    item { Head(p) }
    itemsIndexed(p.tracks, key = { i, t -> "$i${t.id.v}" }) { i, t ->
        TrackLine(t, From.Album, t.id.v == on, { play(i) }, n = i + 1)
    }
}

@UnstableApi
@Composable
private fun Head(p: Album.Page) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val a = p.album
    val saved by remember(a.id) { g.lib.saved(a.id!!) }.collectAsState(false)
    val by = a.artists.firstOrNull()
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Cover(a.art, 232.dp, round = Radius.l)
        T(
            a.title,
            Modifier.padding(start = Space.xl, end = Space.xl, top = Space.l),
            style = Kit.t.title,
            lines = 2,
            align = TextAlign.Center,
        )
        T(
            a.artists.joinToString { it.name },
            Modifier
                .padding(top = Space.xs)
                .tap { by?.id?.let { nav.go(Key.Artist(it.v, by.name)) } },
            style = Kit.t.strong,
            color = Kit.c.sub,
        )
        T(
            listOfNotNull(
                a.year?.toString(),
                count(R.plurals.songs, p.tracks.size),
                span(p.tracks.sumOf { it.ms ?: 0 }),
            ).joinToString(" · "),
            Modifier.padding(top = Space.xs),
            style = Kit.t.sub,
            color = Kit.c.faint,
        )
        Plays({ g.deck.play(p.tracks, 0, From.Album) }, { g.deck.play(p.tracks, 0, From.Album, shuffle = true) }) {
            Btn(if (saved) Icons.Liked else Icons.Heart, { g.bg.launch { g.lib.save(a, !saved) } }, bg = Kit.c.raised)
            Save(p.tracks)
        }
    }
}
