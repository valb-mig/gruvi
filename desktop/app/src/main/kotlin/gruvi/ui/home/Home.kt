package gruvi.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gruvi.event.Ctx.From
import gruvi.mix.Mix
import gruvi.moods.Recap
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.TrackMenu
import gruvi.ui.common.count
import gruvi.ui.kit.Action
import gruvi.ui.kit.Card
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Fab
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Mosaic
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Shelf
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.Tile
import gruvi.ui.kit.Wide
import gruvi.ui.kit.span
import gruvi.ui.kit.tap
import gruvi.ui.kit.tint
import gruvi.ui.kit.wash
import gruvi.ui.mix.Less
import gruvi.ui.mix.because
import gruvi.ui.mix.names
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
import gruvi.ui.res.recent
import gruvi.ui.res.search_cta
import gruvi.ui.res.shows_title
import gruvi.ui.res.songs
import gruvi.util.soft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
    val months by produceState(emptyList<Recap>(), recent) {
        value =
            soft { withContext(Dispatchers.Default) { g.moods.recaps(6) } }.orEmpty()
    }
    val bare = recent?.isEmpty() == true && lists.isEmpty() && artists.isEmpty() && albums.isEmpty() && hints.isEmpty()
    LazyColumn(
        Modifier.fillMaxSize().wash(Kit.c.surface, 280.dp),
        contentPadding = PaddingValues(top = Space.xl, bottom = Pad.calculateBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(Space.xl),
    ) {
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
        val now = all.firstOrNull { it.kind == Mix.Kind.Now }
        val shows = all.firstOrNull { it.kind == Mix.Kind.Shows }
        val made = all - setOfNotNull(now, shows)
        now?.let { item(key = "now") { Now(it) } }
        if (made.isNotEmpty()) {
            item(key = "made") {
                Shelf(stringResource(R.string.made), onMore = { nav.go(Key.Taste) }) {
                    items(made, key = { it.id }) { m -> MixCard(m) }
                }
            }
        }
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
        if (months.isNotEmpty()) {
            item(key = "moods") {
                Months(months) { nav.go(Key.Moods) }
            }
        }
        if (hints.isNotEmpty()) {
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
        recent?.takeIf { it.isNotEmpty() }?.let { r ->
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

@Composable
private fun MixCard(m: Mix) {
    val nav = LocalNav.current
    Tile(title(m), sub(m), { nav.go(Key.Mix(m.id)) }, size = 168.dp) { Mosaic(m.items.map { it.track.art }, 168.dp) }
}

@Composable
private fun Now(m: Mix) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val t = tint(m.items.firstOrNull()?.track?.art)
    val from = t?.let { lerp(Kit.c.raised, Color(it.deep), 0.85f) } ?: Kit.c.raised
    Row(
        Modifier
            .padding(horizontal = Space.l)
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.xl))
            .background(Brush.horizontalGradient(listOf(from, Kit.c.raised)))
            .tap(press = 0.99f) { nav.go(Key.Mix(m.id)) }
            .padding(Space.xl),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xl),
    ) {
        Mosaic(m.items.map { it.track.art }, 176.dp)
        Column(Modifier.weight(1f)) {
            T(title(m), style = Kit.t.sub, color = Kit.c.sub)
            T(sub(m), Modifier.padding(vertical = Space.xs), style = Kit.t.big.copy(fontSize = 32.sp, lineHeight = 36.sp), lines = 2)
            T(
                listOf(names(m.seeds.map { it.name }), count(R.plurals.songs, m.items.size)).filter { it.isNotEmpty() }.joinToString(" · "),
                style = Kit.t.body,
                color = Kit.c.sub,
            )
        }
        Fab(Icons.PlayFill, { g.deck.play(m.tracks, 0, From.Mix) }, size = 56.dp)
    }
}
