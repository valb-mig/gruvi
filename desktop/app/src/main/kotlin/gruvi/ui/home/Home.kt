package gruvi.ui.home

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import gruvi.event.Ctx.From
import gruvi.mix.Mix
import gruvi.track.covers
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.LocalShell
import gruvi.ui.common.TrackMenu
import gruvi.ui.common.count
import gruvi.ui.common.cover
import gruvi.ui.common.playing
import gruvi.ui.kit.Action
import gruvi.ui.kit.Backdrop
import gruvi.ui.kit.Card
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Lit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Shelf
import gruvi.ui.kit.Space
import gruvi.ui.kit.Wide
import gruvi.ui.kit.span
import gruvi.ui.mix.Less
import gruvi.ui.mix.because
import gruvi.ui.mix.sub
import gruvi.ui.mix.title
import gruvi.ui.res.R
import gruvi.ui.res.albums
import gruvi.ui.res.artists
import gruvi.ui.res.based
import gruvi.ui.res.day
import gruvi.ui.res.gate
import gruvi.ui.res.genres
import gruvi.ui.res.hints
import gruvi.ui.res.home_empty
import gruvi.ui.res.home_empty_sub
import gruvi.ui.res.lists
import gruvi.ui.res.recent
import gruvi.ui.res.search_cta
import gruvi.ui.res.shows_title
import gruvi.ui.res.songs
import gruvi.ui.res.styles
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val WIDE = 1100.dp
private val SIDE = 320.dp

@Composable
fun Home() {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val shell = LocalShell.current
    val sheets = LocalSheets.current
    val recent by remember { g.lib.recent(20) }.collectAsState(null)
    val lists by remember { g.lib.lists() }.collectAsState(emptyList())
    val artists by remember { g.lib.artists() }.collectAsState(emptyList())
    val albums by remember { g.lib.albums() }.collectAsState(emptyList())
    val mixes by remember { g.mixes.mixes() }.collectAsState(emptyList())
    val hints by remember { g.mixes.hints() }.collectAsState(emptyList())
    val genres by remember { g.mixes.genres() }.collectAsState(emptyList())
    val on = playing()
    val bare = recent?.isEmpty() == true && lists.isEmpty() && artists.isEmpty() && albums.isEmpty() && hints.isEmpty()
    BoxWithConstraints(Modifier.fillMaxSize().background(Kit.c.bg)) {
        val wide = maxWidth >= WIDE
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxHeight()) {
                Backdrop(cover(), Kit.c.bg, Modifier.fillMaxWidth().height(460.dp))
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = Space.xl, bottom = Pad.calculateBottomPadding()),
                    verticalArrangement = Arrangement.spacedBy(Space.xl),
                ) {
                    if (bare) {
                        item {
                            Box(Modifier.fillParentMaxWidth().fillParentMaxHeight(0.8f), contentAlignment = Alignment.Center) {
                                Empty(Icons.Search, stringResource(R.string.home_empty), stringResource(R.string.home_empty_sub)) {
                                    Action(
                                        stringResource(R.string.search_cta),
                                        { shell.search() },
                                        icon = Icons.Search,
                                        main = true,
                                    )
                                }
                            }
                        }
                    }
                    val (based, all) = mixes.partition { it.kind == Mix.Kind.Based }
                    val parts = all.filter { it.kind == Mix.Kind.Part }
                    val day = all.firstOrNull { it.kind == Mix.Kind.Day }
                    val now = all.firstOrNull { it.kind == Mix.Kind.Now }
                    val styles = all.filter { it.kind == Mix.Kind.Style }
                    val shows = all.firstOrNull { it.kind == Mix.Kind.Shows }
                    val made = all - setOfNotNull(now, day, shows) - parts.toSet() - styles.toSet()
                    now?.takeUnless { on }?.let { m -> stickyHeader(key = "now") { Resume(m, recent.orEmpty()) } }
                    if (parts.isNotEmpty() || day != null) {
                        item(key = "today") { Column { Today(parts, day) } }
                    }
                    if (made.isNotEmpty()) {
                        item(key = "made") { Bento(made) }
                    }
                    row("styles", R.string.styles, styles)
                    shows?.let { m ->
                        item(key = "shows") {
                            Shelf(stringResource(R.string.shows_title), onMore = { nav.go(Key.Mix(m.id)) }) {
                                itemsIndexed(m.items, key = { _, it -> it.track.id.v }) { i, it ->
                                    Wide(it.track.art, it.track.title, it.why?.name, { g.deck.play(m.tracks, i, From.Mix) })
                                }
                            }
                        }
                    }
                    if (based.isNotEmpty()) {
                        item(key = "based") {
                            Shelf(stringResource(R.string.based)) {
                                items(based, key = { it.id }) { m -> MixCard(m) }
                            }
                        }
                    }
                    if (!wide && hints.isNotEmpty()) {
                        item(key = "hints") {
                            Shelf(stringResource(R.string.hints), onMore = { nav.go(Key.Taste) }) {
                                items(hints, key = { it.artist.id!!.v }) { h ->
                                    val a = h.artist
                                    Card(
                                        art = a.art,
                                        title = a.name,
                                        sub = because(h),
                                        onClick = { nav.go(Key.Artist(a.id!!.v, a.name)) },
                                        size = 112.dp,
                                        circle = true,
                                        long = { sheets.open { Less(a) } },
                                    )
                                }
                            }
                        }
                    }
                    if (genres.isNotEmpty()) {
                        item(key = "genres") {
                            Shelf(stringResource(R.string.genres)) {
                                items(genres, key = { it.name }) { x ->
                                    val a = x.gate
                                    Card(
                                        art = a.art,
                                        title = x.name.replaceFirstChar { it.uppercase() },
                                        sub = stringResource(R.string.gate, a.name),
                                        onClick = { a.id?.let { nav.go(Key.Artist(it.v, a.name)) } },
                                    )
                                }
                            }
                        }
                    }
                    recent?.takeIf { !wide && it.isNotEmpty() }?.let { r ->
                        item(key = "recent") {
                            Shelf(stringResource(R.string.recent), onMore = { nav.go(Key.Recent) }) {
                                itemsIndexed(r, key = { _, t -> t.id.v }) { i, t ->
                                    Card(t.art, t.title, t.by, { g.deck.play(r, i, From.Recent) }, long = {
                                        sheets.open { TrackMenu(t, From.Recent) }
                                    })
                                }
                            }
                        }
                    }
                    if (lists.isNotEmpty()) {
                        item(key = "lists") {
                            Shelf(stringResource(R.string.lists), onMore = {
                                nav.tab(Key.Library)
                            }) {
                                items(lists, key = { it.id.v }) { p ->
                                    Card(
                                        p.art,
                                        p.name,
                                        "${count(R.plurals.songs, p.size)} · ${span(p.ms)}",
                                        { nav.go(Key.Playlist(p.id.v, p.name)) },
                                    )
                                }
                            }
                        }
                    }
                    if (artists.isNotEmpty()) {
                        item(key = "artists") {
                            Shelf(stringResource(R.string.artists)) {
                                items(artists, key = { it.id!!.v }) { a ->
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
                    if (albums.isNotEmpty()) {
                        item(key = "albums") {
                            Shelf(stringResource(R.string.albums)) {
                                items(albums, key = { it.id!!.v }) { a ->
                                    Card(
                                        a.art,
                                        a.title,
                                        a.artists.joinToString { it.name },
                                        { nav.go(Key.Album(a.id!!.v, a.title)) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (wide && !bare) Side(hints, recent.orEmpty(), Modifier.width(SIDE).fillMaxHeight())
        }
    }
}

@Composable
private fun MixCard(m: Mix) {
    val nav = LocalNav.current
    Lit(title(m), sub(m), m.tracks.covers(3), { nav.go(Key.Mix(m.id)) }, wide = m.kind == Mix.Kind.Day)
}

private fun LazyListScope.row(
    key: String,
    title: StringResource,
    list: List<Mix>,
) {
    if (list.isEmpty()) return
    item(key = key) {
        Shelf(stringResource(title)) {
            items(list, key = { it.id }) { m -> MixCard(m) }
        }
    }
}
