package gruvi.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.event.Ctx.From
import gruvi.mix.Mix
import gruvi.source.Tier
import gruvi.track.covers
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.TrackMenu
import gruvi.ui.common.count
import gruvi.ui.common.cover
import gruvi.ui.common.playing
import gruvi.ui.kit.Action
import gruvi.ui.kit.Backdrop
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Card
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Header
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Lit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Pill
import gruvi.ui.kit.Shelf
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.Wide
import gruvi.ui.kit.span
import gruvi.ui.kit.tap
import gruvi.ui.mix.Less
import gruvi.ui.mix.because
import gruvi.ui.mix.sub
import gruvi.ui.mix.title
import gruvi.ui.moods.Months
import gruvi.util.soft

@UnstableApi
@Composable
fun Home() {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val sheets = LocalSheets.current
    val recent by remember { g.lib.recent(20) }.collectAsState(null)
    val lists by remember { g.lib.lists() }.collectAsState(emptyList())
    val artists by remember { g.lib.artists() }.collectAsState(emptyList())
    val albums by remember { g.lib.albums() }.collectAsState(emptyList())
    val mixes by remember { g.mixes.mixes() }.collectAsState(emptyList())
    val hints by remember { g.mixes.hints() }.collectAsState(emptyList())
    val genres by remember { g.mixes.genres() }.collectAsState(emptyList())
    val months by produceState(emptyList<Pair<Int, Int>>(), recent) { value = soft { g.moods.months() }.orEmpty() }
    val on = playing()
    val bare = recent?.isEmpty() == true && lists.isEmpty() && artists.isEmpty() && albums.isEmpty() && hints.isEmpty()
    Box(Modifier.fillMaxSize()) {
        Backdrop(cover(), Kit.c.bg, Modifier.fillMaxWidth().height(460.dp))
        LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
            item { Bar() }
            item { Quick() }
            if (bare) {
                item {
                    Empty(Icons.Search, stringResource(R.string.home_empty), stringResource(R.string.home_empty_sub)) {
                        Action(
                            stringResource(R.string.search_cta),
                            { nav.go(Key.Search) },
                            icon = Icons.Search,
                            main = true,
                        )
                    }
                }
            }
            val (based, all) = mixes.partition { it.kind == Mix.Kind.Based }
            val shows = all.firstOrNull { it.kind == Mix.Kind.Shows }
            val now = all.firstOrNull { it.kind == Mix.Kind.Now }
            val whole = all.firstOrNull { it.kind == Mix.Kind.Day }
            val parts = all.filter { it.kind == Mix.Kind.Part }
            val day = listOfNotNull(whole) + parts
            val styles = all.filter { it.kind == Mix.Kind.Style }
            val made = all - setOfNotNull(shows, now) - day.toSet() - styles.toSet()
            now?.takeUnless { on }?.let { m -> stickyHeader(key = "now") { Resume(m, recent.orEmpty()) } }
            if (day.isNotEmpty()) {
                item(key = "day") { Today(whole, parts) }
            }
            shows?.let { m ->
                item(key = "shows") {
                    Shelf(stringResource(R.string.shows_title), null, Icons.Wave, { nav.go(Key.Mix(m.id)) }) {
                        itemsIndexed(m.items, key = { _, it -> it.track.id.v }) { i, it ->
                            Wide(it.track.art, it.track.title, it.why?.name, { g.deck.play(m.tracks, i, From.Mix) }, 240.dp)
                        }
                    }
                }
            }
            if (made.isNotEmpty()) {
                item(key = "made") { Bento(made) }
            }
            if (styles.isNotEmpty()) {
                item(key = "styles") {
                    Shelf(stringResource(R.string.styles), null, Icons.Disc) {
                        items(styles, key = { it.id }) { m -> MixCard(m) }
                    }
                }
            }
            if (based.isNotEmpty()) {
                item(key = "based") {
                    Shelf(stringResource(R.string.based), null, Icons.Library) {
                        items(based, key = { it.id }) { m -> MixCard(m) }
                    }
                }
            }
            if (months.isNotEmpty()) {
                item(key = "moods") {
                    Header(stringResource(R.string.moods), stringResource(R.string.moods_sub), Icons.Hourglass) { nav.go(Key.Moods) }
                    Months(months)
                }
            }
            if (hints.isNotEmpty()) {
                item(key = "hints") {
                    Shelf(stringResource(R.string.hints), null, Icons.User, { nav.go(Key.Taste) }) {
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
                    Shelf(stringResource(R.string.genres), null, Icons.Disc) {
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
            recent?.takeIf { it.isNotEmpty() }?.let { r ->
                item(key = "recent") {
                    Shelf(stringResource(R.string.recent), icon = Icons.History, onMore = { nav.go(Key.Recent) }) {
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
                    Shelf(stringResource(R.string.lists), count(R.plurals.lists, lists.size), Icons.Queue, {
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
                    Shelf(stringResource(R.string.artists), count(R.plurals.artists, artists.size), Icons.User) {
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
                    Shelf(stringResource(R.string.albums), count(R.plurals.albums, albums.size), Icons.Disc) {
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
}

@Composable
private fun MixCard(m: Mix) {
    val nav = LocalNav.current
    Lit(m.tracks.covers(3), title(m), sub(m), { nav.go(Key.Mix(m.id)) }, wide = m.kind == Mix.Kind.Day)
}

@UnstableApi
@Composable
private fun Bar() {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val tier by g.settings.tier.collectAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = Space.s, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Btn(Icons.Search, { nav.go(Key.Search) })
        Spacer(Modifier.weight(1f))
        Pill(listOf(Tier.Eco to "Eco", Tier.Auto to "Auto", Tier.Max to "Max"), tier, g.settings::tier)
        Spacer(Modifier.weight(1f))
        Btn(Icons.Settings, { nav.go(Key.Diag) })
    }
}

@Composable
private fun Quick() {
    val nav = LocalNav.current
    val links: List<Triple<ImageVector, Int, () -> Unit>> =
        listOf(
            Triple(Icons.Heart, R.string.likes) { nav.tab(Key.Likes) },
            Triple(Icons.History, R.string.recent_short) { nav.go(Key.Recent) },
            Triple(Icons.Download, R.string.saved) { nav.go(Key.Saved) },
            Triple(Icons.Disc, R.string.albums) { nav.tab(Key.Library) },
            Triple(Icons.User, R.string.artists) { nav.tab(Key.Library) },
            Triple(Icons.Library, R.string.lists) { nav.tab(Key.Library) },
        )
    Column(
        Modifier.padding(horizontal = Space.l, vertical = Space.s),
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        links.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { (icon, label, go) ->
                    Row(
                        Modifier
                            .weight(1f)
                            .tap(onClick = go)
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Glyph(icon, size = 20.dp)
                        Spacer(Modifier.width(10.dp))
                        T(stringResource(label), style = Kit.t.strong)
                    }
                }
            }
        }
    }
}
