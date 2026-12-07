package gruvi.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import gruvi.catalog.Link
import gruvi.event.Ctx.From
import gruvi.track.Album
import gruvi.track.Artist
import gruvi.track.Track
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.LocalShell
import gruvi.ui.common.Oops
import gruvi.ui.common.Res
import gruvi.ui.common.TrackLine
import gruvi.ui.common.current
import gruvi.ui.common.load
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Field
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Line
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Pill
import gruvi.ui.kit.Space
import gruvi.ui.res.R
import gruvi.ui.res.albums
import gruvi.ui.res.artists
import gruvi.ui.res.no_results
import gruvi.ui.res.search_hint
import gruvi.ui.res.songs
import gruvi.ui.res.videos
import gruvi.util.soft
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private enum class Tab { Songs, Artists, Albums, Videos }

@Composable
fun Search() {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val keys = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    var q by rememberSaveable { mutableStateOf("") }
    var sent by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val recent by remember { g.lib.searches() }.collectAsState(emptyList())
    val hints by produceState(emptyList<String>(), q, sent) {
        if (q.isBlank() || q == sent || Link.id(q) != null) {
            value = emptyList()
            return@produceState
        }
        delay(250)
        value = soft { g.catalog.hints(q) }.orEmpty()
    }
    val send = { s: String ->
        val v = s.trim()
        if (v.isNotEmpty()) {
            q = v
            sent = v
            keys?.hide()
            if (Link.id(v) == null) g.bg.launch { g.tracker.search(v) }
        }
    }
    val shell = LocalShell.current
    LaunchedEffect(shell.find) { focus.requestFocus() }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = Space.xs, end = Space.l, top = Space.xs, bottom = Space.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.xs),
        ) {
            Btn(Icons.Back, nav::back)
            Field(q, { q = it }, stringResource(R.string.search_hint), Modifier.weight(1f), focus, onDone = { send(q) })
        }
        when {
            sent.isNotEmpty() && q == sent && Link.id(sent) != null -> Found(sent, Tab.Videos)
            sent.isNotEmpty() && q == sent -> {
                Pill(
                    listOf(
                        0 to stringResource(R.string.songs),
                        1 to stringResource(R.string.artists),
                        2 to stringResource(R.string.albums),
                        3 to stringResource(R.string.videos),
                    ),
                    tab,
                    { tab = it },
                    Modifier.padding(horizontal = Space.l, vertical = Space.xs),
                )
                Found(sent, Tab.entries[tab])
            }
            q.isNotBlank() ->
                LazyColumn(contentPadding = Pad) {
                    items(
                        hints,
                    ) { h ->
                        Line(
                            h,
                            null,
                            { send(h) },
                            lead = { Glyph(Icons.Search, size = 18.dp, tint = Kit.c.sub) },
                        )
                    }
                }
            else ->
                LazyColumn(contentPadding = Pad) {
                    items(
                        recent,
                    ) { h ->
                        Line(
                            h,
                            null,
                            { send(h) },
                            lead = { Glyph(Icons.History, size = 18.dp, tint = Kit.c.sub) },
                        )
                    }
                }
        }
    }
}

@Composable
private fun Found(
    q: String,
    tab: Tab,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val on = current()
    var retry by remember { mutableIntStateOf(0) }
    val res by load(q, tab, retry) {
        val link = Link.id(q)
        if (link != null) return@load listOfNotNull(g.catalog.track(link))
        when (tab) {
            Tab.Songs -> g.chef.rank(g.catalog.songs(q))
            Tab.Artists -> g.chef.rankArtists(g.catalog.artists(q))
            Tab.Albums -> g.catalog.albums(q)
            Tab.Videos -> g.catalog.videos(q)
        }
    }
    when (val r = res) {
        Res.Wait -> Busy()
        is Res.Err -> Oops(r.e) { retry++ }
        is Res.Ok ->
            if (r.v.isEmpty()) {
                Empty(Icons.Search, stringResource(R.string.no_results), q)
            } else {
                LazyColumn(contentPadding = Pad) {
                    itemsIndexed(r.v, key = { i, _ -> i }) { _, x ->
                        when (x) {
                            is Track ->
                                TrackLine(x, From.Search, x.id.v == on, {
                                    g.bg.launch { g.tracker.pick(x, q) }
                                    g.deck.play(listOf(x), 0, From.Search)
                                })
                            is Artist ->
                                Line(
                                    x.name,
                                    null,
                                    { x.id?.let { nav.go(Key.Artist(it.v, x.name)) } },
                                    art = x.art,
                                    circle = true,
                                )
                            is Album ->
                                Line(
                                    x.title,
                                    listOfNotNull(
                                        x.artists.joinToString { it.name }.ifBlank { null },
                                        x.year?.toString(),
                                    ).joinToString(" · "),
                                    { x.id?.let { nav.go(Key.Album(it.v, x.title)) } },
                                    art = x.art,
                                )
                        }
                    }
                }
            }
    }
}
