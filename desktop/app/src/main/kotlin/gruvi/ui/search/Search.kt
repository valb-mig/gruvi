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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gruvi.app.Graph
import gruvi.catalog.Link
import gruvi.event.Ctx.From
import gruvi.track.Album
import gruvi.track.Artist
import gruvi.track.Track
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.Shell
import gruvi.ui.common.menu
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Card
import gruvi.ui.kit.Chip
import gruvi.ui.kit.Cover
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Field
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.clock
import gruvi.ui.kit.tap
import gruvi.ui.res.R
import gruvi.ui.res.again
import gruvi.ui.res.album
import gruvi.ui.res.albums
import gruvi.ui.res.artists
import gruvi.ui.res.best
import gruvi.ui.res.key_close
import gruvi.ui.res.key_go
import gruvi.ui.res.key_move
import gruvi.ui.res.key_tab
import gruvi.ui.res.label_artist
import gruvi.ui.res.no_results
import gruvi.ui.res.recents
import gruvi.ui.res.search_for
import gruvi.ui.res.search_hint
import gruvi.ui.res.see_more
import gruvi.ui.res.songs
import gruvi.ui.res.videos
import gruvi.ui.res.your_artists
import gruvi.util.soft
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.input.key.Key as Keys

private enum class Tab { All, Songs, Artists, Albums, Videos }

private const val WAIT = 350L
private val round = RoundedCornerShape(Radius.xl)
private val row = RoundedCornerShape(Radius.m)
private val edge = Color(0x24FFFCF5)
private val lit = Color(0x17FFFCF5)

private sealed interface Hit {
    class Song(val t: Track) : Hit

    class Face(val a: Artist) : Hit

    class Disc(val a: Album) : Hit

    class Word(val q: String) : Hit
}

private class Part(
    val title: StringResource,
    val hits: List<Hit>,
    val big: Boolean = false,
    val more: Tab? = null,
)

private class Pack(
    val songs: List<Track> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val albums: List<Album> = emptyList(),
    val videos: List<Track> = emptyList(),
    val hints: List<String> = emptyList(),
)

@Stable
private class Query {
    var q by mutableStateOf("")
    var tab by mutableStateOf(Tab.All)
    var at by mutableIntStateOf(0)
    var last by mutableStateOf<Pack?>(null)
    var logged = ""
    val cache = HashMap<Pair<String, Tab>, Pack>()
}

private val label
    @Composable get() = Kit.t.tiny.copy(fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp, fontWeight = FontWeight.SemiBold)

private val name
    @Composable get() = Kit.t.strong.copy(fontWeight = FontWeight.SemiBold)

private val large
    @Composable get() = Kit.t.strong.copy(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)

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
                    .background(Kit.c.bg)
                    .border(1.dp, edge, round)
                    .tap(press = 1f) {},
            ) {
                Search(s, shell, close)
            }
        }
    }
}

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

private suspend fun fetch(
    g: Graph,
    q: String,
    tab: Tab,
): Pack =
    coroutineScope {
        val link = Link.id(q)
        if (link != null) return@coroutineScope Pack(songs = listOfNotNull(soft { g.catalog.track(link) }))
        when (tab) {
            Tab.All -> {
                val songs = async { soft { g.chef.rank(g.catalog.songs(q)) }.orEmpty() }
                val artists = async { soft { g.chef.rankArtists(g.catalog.artists(q)) }.orEmpty() }
                val albums = async { soft { g.catalog.albums(q) }.orEmpty() }
                val hints = async { soft { g.catalog.hints(q) }.orEmpty() }
                Pack(songs.await(), artists.await(), albums.await(), hints = hints.await())
            }
            Tab.Songs -> Pack(songs = soft { g.chef.rank(g.catalog.songs(q)) }.orEmpty())
            Tab.Artists -> Pack(artists = soft { g.chef.rankArtists(g.catalog.artists(q)) }.orEmpty())
            Tab.Albums -> Pack(albums = soft { g.catalog.albums(q) }.orEmpty())
            Tab.Videos -> Pack(videos = soft { g.catalog.videos(q) }.orEmpty())
        }
    }

private fun parts(
    p: Pack,
    q: String,
    tab: Tab,
): List<Part> =
    when (tab) {
        Tab.All -> {
            val who = p.artists.firstOrNull()?.takeIf { it.name.contains(q, ignoreCase = true) }
            val top = p.songs.firstOrNull().takeIf { who == null }
            val best: Hit? = who?.let { Hit.Face(it) } ?: top?.let { Hit.Song(it) }
            listOf(
                Part(R.string.best, listOfNotNull(best), big = true),
                Part(R.string.songs, p.songs.filter { it != top }.take(4).map { Hit.Song(it) }, more = Tab.Songs),
                Part(R.string.artists, p.artists.filter { it != who }.take(2).map { Hit.Face(it) }, more = Tab.Artists),
                Part(R.string.albums, p.albums.take(3).map { Hit.Disc(it) }, more = Tab.Albums),
                Part(R.string.search_for, p.hints.filterNot { it.equals(q, ignoreCase = true) }.take(3).map { Hit.Word(it) }),
            )
        }
        Tab.Songs -> listOf(Part(R.string.songs, p.songs.map { Hit.Song(it) }))
        Tab.Artists -> listOf(Part(R.string.artists, p.artists.map { Hit.Face(it) }))
        Tab.Albums -> listOf(Part(R.string.albums, p.albums.map { Hit.Disc(it) }))
        Tab.Videos -> listOf(Part(R.string.videos, p.videos.map { Hit.Song(it) }))
    }.filter { it.hits.isNotEmpty() }

@Composable
private fun ColumnScope.Search(
    s: Query,
    shell: Shell,
    close: () -> Unit,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val focus = remember { FocusRequester() }
    val recent by remember { g.lib.searches() }.collectAsState(emptyList())
    val played by remember { g.lib.recent(4) }.collectAsState(emptyList())
    val people by remember { g.lib.artists() }.collectAsState(emptyList())
    val q = s.q.trim()
    val fresh by produceState<Pack?>(null, q, s.tab) {
        if (q.isEmpty()) return@produceState
        s.cache[q to s.tab]?.let {
            value = it
            return@produceState
        }
        if (Link.id(q) == null) delay(WAIT)
        val p = fetch(g, q, s.tab)
        s.cache[q to s.tab] = p
        value = p
    }
    fresh?.let { s.last = it }
    val pack = fresh ?: s.last
    val list =
        if (q.isEmpty()) {
            listOf(Part(R.string.again, played.map { Hit.Song(it) })).filter { it.hits.isNotEmpty() }
        } else {
            pack?.let { parts(it, q, s.tab) }.orEmpty()
        }
    val hits = list.flatMap { it.hits }
    val go: (Hit) -> Unit = { h ->
        if (q.isNotEmpty() && h !is Hit.Word && s.logged != q && Link.id(q) == null) {
            s.logged = q
            g.bg.launch { g.tracker.search(q) }
        }
        when (h) {
            is Hit.Song -> {
                if (q.isNotEmpty()) g.bg.launch { g.tracker.pick(h.t, q) }
                g.deck.play(listOf(h.t), 0, From.Search)
            }
            is Hit.Face ->
                h.a.id?.let {
                    nav.go(Key.Artist(it.v, h.a.name))
                    close()
                }
            is Hit.Disc ->
                h.a.id?.let {
                    nav.go(Key.Album(it.v, h.a.title))
                    close()
                }
            is Hit.Word -> {
                s.q = h.q
                s.at = 0
            }
        }
    }
    LaunchedEffect(shell.find) {
        if (shell.seed.isNotEmpty()) {
            s.q = shell.seed
            s.at = 0
        }
        focus.requestFocus()
    }
    Column(
        Modifier.weight(1f, fill = false).onPreviewKeyEvent { e ->
            if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when (e.key) {
                Keys.DirectionDown -> s.at = (s.at + 1).coerceAtMost((hits.size - 1).coerceAtLeast(0))
                Keys.DirectionUp -> s.at = (s.at - 1).coerceAtLeast(0)
                Keys.Enter, Keys.NumPadEnter -> hits.getOrNull(s.at)?.let(go)
                Keys.Tab -> {
                    if (q.isEmpty()) return@onPreviewKeyEvent false
                    val n = Tab.entries.size
                    s.tab = Tab.entries[(s.tab.ordinal + if (e.isShiftPressed) n - 1 else 1) % n]
                    s.at = 0
                }
                else -> return@onPreviewKeyEvent false
            }
            true
        },
    ) {
        val line = Kit.c.line
        Row(
            Modifier
                .fillMaxWidth()
                .drawBehind { drawLine(line, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }
                .padding(horizontal = Space.xl, vertical = Space.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Field(s.q, {
                s.q = it
                s.at = 0
            }, stringResource(R.string.search_hint), Modifier.weight(1f), focus, big = true)
            Cap("Esc")
        }
        Column(
            Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(start = Space.s, end = Space.s, top = Space.m, bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            when {
                q.isEmpty() -> {
                    if (recent.isNotEmpty()) {
                        Section(R.string.recents) {
                            FlowRow(
                                Modifier.padding(horizontal = Space.m),
                                horizontalArrangement = Arrangement.spacedBy(Space.s),
                                verticalArrangement = Arrangement.spacedBy(Space.s),
                            ) {
                                recent.take(8).forEach { r ->
                                    Chip(r, icon = Icons.History, tone = Kit.c.text, onClick = {
                                        s.q = r
                                        s.at = 0
                                    })
                                }
                            }
                        }
                    }
                    Parts(list, s, q, go)
                    if (people.isNotEmpty()) {
                        Section(R.string.your_artists) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = Space.s), horizontalArrangement = Arrangement.SpaceBetween) {
                                people.take(6).forEach { a ->
                                    Card(a.art, a.name, null, {
                                        a.id?.let {
                                            nav.go(Key.Artist(it.v, a.name))
                                            close()
                                        }
                                    }, size = 88.dp, circle = true)
                                }
                            }
                        }
                    }
                }
                pack == null -> Busy()
                list.isEmpty() -> Empty(Icons.Search, stringResource(R.string.no_results), q)
                else -> Parts(list, s, q, go)
            }
        }
        Help(q.isNotEmpty())
    }
}

@Composable
private fun Parts(
    list: List<Part>,
    s: Query,
    q: String,
    go: (Hit) -> Unit,
) {
    val starts = list.runningFold(0) { n, p -> n + p.hits.size }
    list.forEachIndexed { k, part ->
        Section(
            part.title,
            part.more?.let { t ->
                {
                    s.tab = t
                    s.at = 0
                }
            },
        ) {
            part.hits.forEachIndexed { i, h -> Pick(h, q, starts[k] + i == s.at, part.big) { go(h) } }
        }
    }
}

@Composable
private fun Section(
    title: StringResource,
    more: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = Space.m, end = Space.s, top = Space.xs, bottom = Space.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            T(stringResource(title).uppercase(), Modifier.weight(1f), style = label, color = Kit.c.sub)
            more?.let {
                T(stringResource(R.string.see_more), Modifier.tap(press = 0.98f, onClick = it), style = label, color = Kit.c.faint)
            }
        }
        content()
    }
}

@Composable
private fun Pick(
    h: Hit,
    q: String,
    on: Boolean,
    big: Boolean,
    go: () -> Unit,
) {
    val bring = remember { BringIntoViewRequester() }
    LaunchedEffect(on) { if (on) bring.bringIntoView() }
    val long = if (h is Hit.Song) menu(h.t, From.Search) else null
    val size = if (big) 56.dp else 40.dp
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
            .bringIntoViewRequester(bring)
            .then(if (on) Modifier.background(lit, row).border(1.dp, edge, row) else Modifier)
            .tap(press = 0.99f, shape = row, long = long, onClick = go)
            .padding(horizontal = Space.m, vertical = 6.dp),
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
        val side = if (on) "Enter" else (h as? Hit.Song)?.t?.ms?.let(::clock)
        side?.let { T(it, style = label.copy(letterSpacing = 0.sp), color = if (on) Kit.c.text else Kit.c.faint) }
    }
}

@Composable
private fun Cap(key: String) =
    T(
        key,
        Modifier.border(1.dp, Kit.c.line, RoundedCornerShape(Radius.s)).padding(horizontal = 6.dp, vertical = 1.dp),
        style = label.copy(letterSpacing = 0.sp),
        color = Kit.c.faint,
    )

@Composable
private fun Help(typing: Boolean) {
    val line = Kit.c.line
    Row(
        Modifier
            .fillMaxWidth()
            .drawBehind { drawLine(line, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }
            .padding(horizontal = Space.xl, vertical = Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        Hint("↑↓", R.string.key_move)
        Hint("Enter", R.string.key_go)
        if (typing) Hint("Tab", R.string.key_tab)
        Hint("Esc", R.string.key_close)
    }
}

@Composable
private fun Hint(
    key: String,
    text: StringResource,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Cap(key)
        T(stringResource(text), style = Kit.t.tiny, color = Kit.c.faint)
    }
}
