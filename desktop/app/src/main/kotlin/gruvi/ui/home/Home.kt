package gruvi.ui.home

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import gruvi.event.Ctx.From
import gruvi.mix.Mix
import gruvi.source.Tier
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.TrackMenu
import gruvi.ui.common.count
import gruvi.ui.kit.Action
import gruvi.ui.kit.Card
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Header
import gruvi.ui.kit.Icons
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Mosaic
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Pill
import gruvi.ui.kit.Shelf
import gruvi.ui.kit.Space
import gruvi.ui.kit.Tile
import gruvi.ui.kit.span
import gruvi.ui.mix.Less
import gruvi.ui.mix.because
import gruvi.ui.mix.sub
import gruvi.ui.mix.title
import gruvi.ui.moods.Months
import gruvi.ui.res.R
import gruvi.ui.res.albums
import gruvi.ui.res.artists
import gruvi.ui.res.based
import gruvi.ui.res.gate
import gruvi.ui.res.genres
import gruvi.ui.res.hints
import gruvi.ui.res.home_empty
import gruvi.ui.res.home_empty_sub
import gruvi.ui.res.lists
import gruvi.ui.res.made
import gruvi.ui.res.made_sub
import gruvi.ui.res.moods
import gruvi.ui.res.moods_sub
import gruvi.ui.res.recent
import gruvi.ui.res.search_cta
import gruvi.ui.res.songs
import gruvi.util.soft
import org.jetbrains.compose.resources.stringResource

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
    val bare = recent?.isEmpty() == true && lists.isEmpty() && artists.isEmpty() && albums.isEmpty() && hints.isEmpty()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
        item { Bar() }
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
        val (based, made) = mixes.partition { it.kind == Mix.Kind.Based }
        if (made.isNotEmpty()) {
            item(key = "made") {
                Shelf(stringResource(R.string.made), stringResource(R.string.made_sub), Icons.Wave, { nav.go(Key.Taste) }) {
                    items(made, key = { it.id }) { m -> MixCard(m) }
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

@Composable
private fun MixCard(m: Mix) {
    val nav = LocalNav.current
    Tile(title(m), sub(m), { nav.go(Key.Mix(m.id)) }) { Mosaic(m.items.map { it.track.art }, 140.dp) }
}

@Composable
private fun Bar() {
    val g = LocalGraph.current
    val tier by g.settings.tier.collectAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.s, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.weight(1f))
        Pill(listOf(Tier.Eco to "Eco", Tier.Auto to "Auto", Tier.Max to "Max"), tier, g.settings::tier)
        Spacer(Modifier.weight(1f))
    }
}
