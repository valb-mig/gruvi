package gruvi.ui.search

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.catalog.Found
import gruvi.catalog.Link
import gruvi.catalog.Scope
import gruvi.event.Ctx.From
import gruvi.track.Album
import gruvi.track.Artist
import gruvi.track.Track
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.menu
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Card
import gruvi.ui.kit.Chip
import gruvi.ui.kit.Cover
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Field
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Pill
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.clock
import gruvi.ui.kit.tap
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val WAIT = 350L
private val row = RoundedCornerShape(Radius.m)

private sealed interface Hit {
    class Song(val t: Track) : Hit

    class Face(val a: Artist) : Hit

    class Disc(val a: Album) : Hit

    class Word(val q: String) : Hit
}

private class Part(
    @StringRes val title: Int,
    val hits: List<Hit>,
    val big: Boolean = false,
    val more: Scope? = null,
)

private val label
    @Composable get() = Kit.t.tiny.copy(fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp, fontWeight = FontWeight.SemiBold)

private val name
    @Composable get() = Kit.t.strong.copy(fontWeight = FontWeight.SemiBold)

private val large
    @Composable get() = Kit.t.strong.copy(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)

private fun mark(
    text: String,
    q: String,
): AnnotatedString =
    buildAnnotatedString {
        append(text)
        val k = q.trim()
        val i = if (k.isEmpty()) -1 else text.indexOf(k, ignoreCase = true)
        if (i >= 0) addStyle(SpanStyle(fontWeight = FontWeight.ExtraBold), i, i + k.length)
    }

private fun parts(
    p: Found,
    q: String,
    scope: Scope,
): List<Part> =
    when (scope) {
        Scope.All -> {
            val who = p.lead(q)
            val top = p.songs.firstOrNull().takeIf { who == null }
            val best: Hit? = who?.let { Hit.Face(it) } ?: top?.let { Hit.Song(it) }
            listOf(
                Part(R.string.best, listOfNotNull(best), big = true),
                Part(R.string.songs, p.songs.filter { it != top }.take(4).map { Hit.Song(it) }, more = Scope.Songs),
                Part(R.string.artists, p.artists.filter { it != who }.take(2).map { Hit.Face(it) }, more = Scope.Artists),
                Part(R.string.albums, p.albums.take(3).map { Hit.Disc(it) }, more = Scope.Albums),
                Part(R.string.search_for, p.hints.filterNot { it.equals(q, ignoreCase = true) }.take(3).map { Hit.Word(it) }),
            )
        }
        Scope.Songs -> listOf(Part(R.string.songs, p.songs.map { Hit.Song(it) }))
        Scope.Artists -> listOf(Part(R.string.artists, p.artists.map { Hit.Face(it) }))
        Scope.Albums -> listOf(Part(R.string.albums, p.albums.map { Hit.Disc(it) }))
        Scope.Videos -> listOf(Part(R.string.videos, p.videos.map { Hit.Song(it) }))
    }.filter { it.hits.isNotEmpty() }

@UnstableApi
@Composable
fun Search() {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val keys = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    var q by rememberSaveable { mutableStateOf("") }
    var scope by rememberSaveable { mutableStateOf(Scope.All) }
    var logged by rememberSaveable { mutableStateOf("") }
    val cache = remember { HashMap<Pair<String, Scope>, Found>() }
    var last by remember { mutableStateOf<Found?>(null) }
    val recent by remember { g.lib.searches() }.collectAsState(emptyList())
    val played by remember { g.lib.recent(4) }.collectAsState(emptyList())
    val people by remember { g.lib.artists() }.collectAsState(emptyList())
    val k = q.trim()
    val fresh by produceState<Found?>(null, k, scope) {
        if (k.isEmpty()) return@produceState
        cache[k to scope]?.let {
            value = it
            return@produceState
        }
        if (Link.id(k) == null) delay(WAIT)
        val f = g.chef.find(k, scope)
        cache[k to scope] = f
        value = f
    }
    LaunchedEffect(fresh) { fresh?.let { last = it } }
    val found = fresh ?: last
    val list =
        if (k.isEmpty()) {
            listOf(Part(R.string.again, played.map { Hit.Song(it) })).filter { it.hits.isNotEmpty() }
        } else {
            found?.let { parts(it, k, scope) }.orEmpty()
        }
    val log = {
        if (k.isNotEmpty() && logged != k && Link.id(k) == null) {
            logged = k
            g.bg.launch { g.tracker.search(k) }
        }
    }
    val go: (Hit) -> Unit = { h ->
        if (h !is Hit.Word) log()
        when (h) {
            is Hit.Song -> {
                if (k.isNotEmpty()) g.bg.launch { g.tracker.pick(h.t, k) }
                keys?.hide()
                g.deck.play(listOf(h.t), 0, From.Search)
            }
            is Hit.Face -> h.a.id?.let { nav.go(Key.Artist(it.v, h.a.name)) }
            is Hit.Disc -> h.a.id?.let { nav.go(Key.Album(it.v, h.a.title)) }
            is Hit.Word -> q = h.q
        }
    }
    LaunchedEffect(Unit) { if (q.isEmpty()) focus.requestFocus() }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = Space.xs, end = Space.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.xs),
        ) {
            Btn(Icons.Back, nav::back)
            Field(q, { q = it }, stringResource(R.string.search_hint), Modifier.weight(1f), focus, big = true, onDone = {
                keys?.hide()
                log()
            })
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Kit.c.line))
        if (k.isNotEmpty()) {
            Pill(
                listOf(
                    Scope.All to stringResource(R.string.all),
                    Scope.Songs to stringResource(R.string.songs),
                    Scope.Artists to stringResource(R.string.artists),
                    Scope.Albums to stringResource(R.string.albums),
                    Scope.Videos to stringResource(R.string.videos),
                ),
                scope,
                { scope = it },
                Modifier.padding(horizontal = Space.l, vertical = Space.s),
            )
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(top = Space.s, bottom = Pad.calculateBottomPadding())) {
            when {
                k.isEmpty() -> {
                    if (recent.isNotEmpty()) {
                        item {
                            Section(R.string.recents) {
                                FlowRow(
                                    Modifier.padding(horizontal = Space.l),
                                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                                    verticalArrangement = Arrangement.spacedBy(Space.s),
                                ) {
                                    recent.take(8).forEach { r -> Chip(r, icon = Icons.History, tone = Kit.c.text, onClick = { q = r }) }
                                }
                            }
                        }
                    }
                    show(list, k, go)
                    if (people.isNotEmpty()) {
                        item {
                            Section(R.string.your_artists) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = Space.l),
                                    horizontalArrangement = Arrangement.spacedBy(Space.m),
                                ) {
                                    items(people.take(12), key = { it.id?.v ?: it.name }) { a ->
                                        Card(a.art, a.name, null, {
                                            a.id?.let { nav.go(Key.Artist(it.v, a.name)) }
                                        }, size = 84.dp, circle = true)
                                    }
                                }
                            }
                        }
                    }
                }
                found == null -> item { Busy() }
                list.isEmpty() -> item { Empty(Icons.Search, stringResource(R.string.no_results), k) }
                else -> show(list, k, go) { scope = it }
            }
        }
    }
}

@UnstableApi
private fun LazyListScope.show(
    list: List<Part>,
    q: String,
    go: (Hit) -> Unit,
    more: (Scope) -> Unit = {},
) {
    list.forEach { part ->
        item(key = "h${part.title}") { Head(part.title, part.more?.let { s -> { more(s) } }) }
        items(part.hits.size, key = { "${part.title}-$it" }) { i ->
            val h = part.hits[i]
            Pick(h, q, part.big) { go(h) }
        }
    }
}

@Composable
private fun Head(
    @StringRes title: Int,
    more: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = Space.l, end = Space.m, top = Space.m, bottom = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        T(stringResource(title).uppercase(), Modifier.weight(1f), style = label, color = Kit.c.sub)
        more?.let {
            T(
                stringResource(R.string.see_more),
                Modifier.tap(press = 0.98f, onClick = it).padding(Space.xs),
                style = label,
                color = Kit.c.faint,
            )
        }
    }
}

@Composable
private fun Section(
    @StringRes title: Int,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        Head(title)
        content()
    }
}

@UnstableApi
@Composable
private fun Pick(
    h: Hit,
    q: String,
    big: Boolean,
    go: () -> Unit,
) {
    val long = if (h is Hit.Song) menu(h.t, From.Search) else null
    val size = if (big) 56.dp else 44.dp
    val album = stringResource(R.string.album)
    val artist = stringResource(R.string.label_artist)
    val (title, sub) =
        when (h) {
            is Hit.Song -> h.t.title to h.t.by
            is Hit.Face -> h.a.name to artist
            is Hit.Disc ->
                h.a.title to
                    listOfNotNull(album, h.a.artists.joinToString { it.name }.ifBlank { null }, h.a.year?.toString()).joinToString(" · ")
            is Hit.Word -> h.q to null
        }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.s)
            .clip(row)
            .tap(press = 0.985f, long = long, onClick = go)
            .padding(horizontal = Space.s, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        when (h) {
            is Hit.Song -> Cover(h.t.art, size)
            is Hit.Face -> Cover(h.a.art, size, circle = true)
            is Hit.Disc -> Cover(h.a.art, size)
            is Hit.Word -> Box(Modifier.size(size), contentAlignment = Alignment.Center) {
                Glyph(Icons.Search, size = 18.dp, tint = Kit.c.sub)
            }
        }
        Column(Modifier.weight(1f)) {
            T(mark(title, q), style = if (big) large else name)
            sub?.let { T(mark(it, q), style = Kit.t.sub, color = Kit.c.sub) }
        }
        (h as? Hit.Song)?.t?.ms?.let { T(clock(it), style = label.copy(letterSpacing = 0.sp), color = Kit.c.faint) }
    }
}
