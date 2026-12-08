package gruvi.ui.search

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import gruvi.catalog.Link
import gruvi.event.Ctx.From
import gruvi.track.Album
import gruvi.track.Artist
import gruvi.track.Track
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.Shell
import gruvi.ui.common.Oops
import gruvi.ui.common.Res
import gruvi.ui.common.TrackLine
import gruvi.ui.common.current
import gruvi.ui.common.load
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Field
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Line
import gruvi.ui.kit.Pill
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.tap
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

private val round = RoundedCornerShape(Radius.xl)
private val pad = PaddingValues(bottom = Space.s)

@Stable
private class Query {
    var q by mutableStateOf("")
    var sent by mutableStateOf("")
    var tab by mutableIntStateOf(0)
}

@Composable
fun BoxScope.Finder(shell: Shell) {
    val s = remember { Query() }
    val close = { shell.finder = false }
    AnimatedVisibility(shell.finder, enter = fadeIn(tween(150)), exit = fadeOut(tween(150))) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .tap(press = 1f, onClick = close),
        )
    }
    BoxWithConstraints(Modifier.matchParentSize(), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            shell.finder,
            enter = fadeIn(tween(150)) + scaleIn(tween(180), initialScale = 0.97f),
            exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.97f),
        ) {
            Column(
                Modifier
                    .padding(top = 72.dp, start = Space.xl, end = Space.xl)
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .heightIn(max = (maxHeight - 144.dp).coerceAtLeast(240.dp))
                    .shadow(24.dp, round)
                    .clip(round)
                    .background(Kit.c.surface)
                    .border(1.dp, Kit.c.line, round)
                    .tap(press = 1f) {},
            ) {
                Search(s, shell.find, close)
            }
        }
    }
}

@Composable
private fun ColumnScope.Search(
    s: Query,
    ask: Int,
    close: () -> Unit,
) {
    val g = LocalGraph.current
    val focus = remember { FocusRequester() }
    val recent by remember { g.lib.searches() }.collectAsState(emptyList())
    val hints by produceState(emptyList<String>(), s.q, s.sent) {
        if (s.q.isBlank() || s.q == s.sent || Link.id(s.q) != null) {
            value = emptyList()
            return@produceState
        }
        delay(250)
        value = soft { g.catalog.hints(s.q) }.orEmpty()
    }
    val send = { v: String ->
        val t = v.trim()
        if (t.isNotEmpty()) {
            s.q = t
            s.sent = t
            if (Link.id(t) == null) g.bg.launch { g.tracker.search(t) }
        }
    }
    LaunchedEffect(ask) { focus.requestFocus() }
    Row(
        Modifier.fillMaxWidth().padding(Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Field(s.q, { s.q = it }, stringResource(R.string.search_hint), Modifier.weight(1f), focus, onDone = { send(s.q) })
        T("Esc", Modifier.padding(end = Space.s), style = Kit.t.tiny, color = Kit.c.faint)
    }
    when {
        s.sent.isNotEmpty() && s.q == s.sent && Link.id(s.sent) != null -> Found(s.sent, Tab.Videos, close)
        s.sent.isNotEmpty() && s.q == s.sent -> {
            Pill(
                listOf(
                    0 to stringResource(R.string.songs),
                    1 to stringResource(R.string.artists),
                    2 to stringResource(R.string.albums),
                    3 to stringResource(R.string.videos),
                ),
                s.tab,
                { s.tab = it },
                Modifier.padding(horizontal = Space.l, vertical = Space.xs),
            )
            Found(s.sent, Tab.entries[s.tab], close)
        }
        s.q.isNotBlank() -> Words(hints, Icons.Search, send)
        else -> Words(recent, Icons.History, send)
    }
}

@Composable
private fun ColumnScope.Words(
    list: List<String>,
    icon: ImageVector,
    send: (String) -> Unit,
) {
    LazyColumn(Modifier.weight(1f, fill = false), contentPadding = pad) {
        items(list) { h -> Line(h, null, { send(h) }, lead = { Glyph(icon, size = 18.dp, tint = Kit.c.sub) }) }
    }
}

@Composable
private fun ColumnScope.Found(
    q: String,
    tab: Tab,
    close: () -> Unit,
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
    val go = { k: Key ->
        nav.go(k)
        close()
    }
    when (val r = res) {
        Res.Wait -> Busy()
        is Res.Err -> Oops(r.e) { retry++ }
        is Res.Ok ->
            if (r.v.isEmpty()) {
                Empty(Icons.Search, stringResource(R.string.no_results), q)
            } else {
                LazyColumn(Modifier.weight(1f, fill = false), contentPadding = pad) {
                    itemsIndexed(r.v, key = { i, _ -> i }) { _, x ->
                        when (x) {
                            is Track ->
                                TrackLine(x, From.Search, x.id.v == on, {
                                    g.bg.launch { g.tracker.pick(x, q) }
                                    g.deck.play(listOf(x), 0, From.Search)
                                })
                            is Artist ->
                                Line(x.name, null, { x.id?.let { go(Key.Artist(it.v, x.name)) } }, art = x.art, circle = true)
                            is Album ->
                                Line(
                                    x.title,
                                    listOfNotNull(
                                        x.artists.joinToString {
                                            it.name
                                        }.ifBlank { null },
                                        x.year?.toString(),
                                    ).joinToString(" · "),
                                    { x.id?.let { go(Key.Album(it.v, x.title)) } },
                                    art = x.art,
                                )
                        }
                    }
                }
            }
    }
}
