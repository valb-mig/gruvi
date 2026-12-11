package gruvi.ui.album

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import gruvi.event.Ctx.From
import gruvi.track.Album
import gruvi.track.covers
import gruvi.track.feats
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.Oops
import gruvi.ui.common.Plays
import gruvi.ui.common.Poster
import gruvi.ui.common.Res
import gruvi.ui.common.Save
import gruvi.ui.common.Stuck
import gruvi.ui.common.Top
import gruvi.ui.common.TrackLine
import gruvi.ui.common.current
import gruvi.ui.common.facts
import gruvi.ui.common.load
import gruvi.ui.kit.Bleed
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Space
import gruvi.ui.kit.Swap
import gruvi.ui.mix.names
import gruvi.ui.res.R
import gruvi.ui.res.album
import gruvi.ui.res.feat
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun AlbumPage(k: Key.Album) {
    val g = LocalGraph.current
    var retry by remember { mutableIntStateOf(0) }
    val res by load(k.id, retry) { g.catalog.album(Album.Id(k.id)) }
    val on = current()
    val state = rememberLazyListState()
    val page = (res as? Res.Ok)?.v
    Box(Modifier.fillMaxSize().background(Kit.c.bg)) {
        LazyColumn(Modifier.fillMaxSize(), state, contentPadding = Pad) {
            when (val r = res) {
                Res.Wait -> {
                    item { Top() }
                    item { Busy() }
                }
                is Res.Err -> {
                    item { Top() }
                    item { Oops(r.e) { retry++ } }
                }
                is Res.Ok -> body(r.v, on) { i -> g.deck.play(r.v.tracks, i, From.Album) }
            }
        }
        page?.let { p -> Stuck(state, p.album.title, p.tracks.covers()) { g.deck.play(p.tracks, 0, From.Album) } }
    }
}

private fun LazyListScope.body(
    p: Album.Page,
    on: String?,
    play: (Int) -> Unit,
) {
    item { Head(p) }
    itemsIndexed(p.tracks, key = { i, t -> "$i${t.id.v}" }) { i, t ->
        val with = t.feats(p.album.artists).map { it.name }
        val by = if (with.isEmpty()) null else stringResource(R.string.feat, names(with))
        TrackLine(t, From.Album, t.id.v == on, { play(i) }, n = i + 1, by = by)
    }
}

@Composable
private fun Head(p: Album.Page) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val a = p.album
    val saved by remember(a.id) { g.lib.saved(a.id!!) }.collectAsState(false)
    val by = a.artists.firstOrNull()
    Poster(
        a.title,
        a.art,
        facts(p.tracks),
        top = { Top() },
        label = listOfNotNull(stringResource(R.string.album), a.year?.toString()).joinToString(" · "),
        sub = names(a.artists.map { it.name }),
        onSub = by?.id?.let { id -> { nav.go(Key.Artist(id.v, by.name)) } },
        back = { Bleed(a.art, Kit.c.bg, Modifier.matchParentSize(), part = 0.68f) },
        actions = {
            Plays(
                { g.deck.play(p.tracks, 0, From.Album) },
                { g.deck.play(p.tracks, 0, From.Album, shuffle = true) },
                Modifier.padding(top = Space.s),
            ) {
                Btn(if (saved) Icons.Liked else Icons.Heart, { g.bg.launch { g.lib.save(a, !saved) } }, bg = Kit.c.raised, swap = Swap.Pop)
                Save(p.tracks)
            }
        },
    )
}
