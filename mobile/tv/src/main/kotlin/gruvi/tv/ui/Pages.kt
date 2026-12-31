package gruvi.tv.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import gruvi.event.Ctx.From
import gruvi.track.Album
import gruvi.track.Art
import gruvi.track.Artist
import gruvi.track.Track
import gruvi.tv.R
import gruvi.tv.ui.kit.Action
import gruvi.tv.ui.kit.Busy
import gruvi.tv.ui.kit.Cover
import gruvi.tv.ui.kit.Icons
import gruvi.tv.ui.kit.Kit
import gruvi.tv.ui.kit.Line
import gruvi.tv.ui.kit.Note
import gruvi.tv.ui.kit.Shelf
import gruvi.tv.ui.kit.Space
import gruvi.tv.ui.kit.T
import gruvi.util.soft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@UnstableApi
@Composable
fun Likes() {
    val g = LocalGraph.current
    val list by remember { g.lib.likes() }.collectAsState(null)
    Page(stringResource(R.string.likes), null, list?.firstOrNull()?.art, list, From.Likes)
}

@UnstableApi
@Composable
fun MixPage(k: Key.Mix) {
    val g = LocalGraph.current
    val all by remember { g.mixes.mixes() }.collectAsState(null)
    val m = all?.firstOrNull { it.id == k.id }
    Page(
        m?.let { title(it) }.orEmpty(),
        m?.let { names(it.seeds.map { a -> a.name }) },
        m?.let { it.seeds.firstNotNullOfOrNull { a -> a.art } ?: it.tracks.firstNotNullOfOrNull { t -> t.art } },
        m?.tracks,
        From.Mix,
    )
}

@UnstableApi
@Composable
fun ListPage(k: Key.Playlist) {
    val g = LocalGraph.current
    val lists by remember { g.lib.lists() }.collectAsState(emptyList())
    val p = lists.firstOrNull { it.id.v == k.id }
    val list by remember(p?.id) { p?.let { g.lib.list(it.id) } ?: flowOf(null) }.collectAsState(null)
    Page(k.name, null, p?.art ?: list?.firstOrNull()?.art, list, From.Playlist)
}

private sealed interface Load<out T> {
    data object Wait : Load<Nothing>

    data object Fail : Load<Nothing>

    data class Done<T>(val v: T) : Load<T>
}

@UnstableApi
@Composable
private fun <T : Any> load(
    id: String,
    turn: Int,
    get: suspend () -> T,
): Load<T> {
    val s by produceState<Load<T>>(Load.Wait, id, turn) {
        value = Load.Wait
        value = withContext(Dispatchers.IO) { soft { get() } }?.let { Load.Done(it) } ?: Load.Fail
    }
    return s
}

@Composable
private fun Failed(retry: () -> Unit) =
    Note(Icons.Offline, stringResource(R.string.load_failed), stringResource(R.string.fault_network)) {
        Action(stringResource(R.string.retry), retry, icon = Icons.Retry, main = true)
    }

@UnstableApi
@Composable
fun AlbumPage(k: Key.Album) {
    val g = LocalGraph.current
    var turn by remember { mutableIntStateOf(0) }
    val s = load(k.id, turn) { g.catalog.album(Album.Id(k.id)) }
    if (s is Load.Fail) return Failed { turn++ }
    val p = (s as? Load.Done)?.v
    val on by remember { g.lib.saved(Album.Id(k.id)) }.collectAsState(false)
    Page(
        p?.album?.title ?: k.title,
        p?.album?.artists?.joinToString { it.name },
        p?.album?.art,
        p?.tracks,
        From.Album,
        action = {
            p?.let {
                val name = stringResource(if (on) R.string.saved else R.string.save)
                Action(name, { g.bg.launch { g.lib.save(it.album, !on) } }, icon = if (on) Icons.Check else Icons.Plus)
            }
        },
    )
}

@UnstableApi
@Composable
fun ArtistPage(k: Key.Artist) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    var turn by remember { mutableIntStateOf(0) }
    val s = load(k.id, turn) { g.catalog.artist(Artist.Id(k.id)) }
    if (s is Load.Fail) return Failed { turn++ }
    val p = (s as? Load.Done)?.v
    val on by remember { g.lib.follows(Artist.Id(k.id)) }.collectAsState(false)
    Page(
        p?.artist?.name ?: k.name,
        null,
        p?.artist?.art,
        p?.top,
        From.Artist,
        circle = true,
        action = {
            p?.let {
                val name = stringResource(if (on) R.string.following else R.string.follow)
                Action(name, { g.bg.launch { g.lib.follow(it.artist, !on) } }, icon = if (on) Icons.Check else Icons.Plus)
            }
        },
    ) {
        val discs = p?.let { it.albums + it.singles }.orEmpty()
        val near = p?.related.orEmpty()
        if (discs.isNotEmpty()) item(key = "albums") { Shelf(stringResource(R.string.albums)) { discs(discs, nav) } }
        if (near.isNotEmpty()) item(key = "related") { Shelf(stringResource(R.string.related)) { faces(near, nav) } }
    }
}

@UnstableApi
@Composable
private fun Page(
    title: String,
    sub: String?,
    art: Art?,
    list: List<Track>?,
    from: From,
    circle: Boolean = false,
    action: (@Composable () -> Unit)? = null,
    tail: LazyListScope.() -> Unit = {},
) {
    val g = LocalGraph.current
    val now by g.deck.now.collectAsState()
    val main = remember { FocusRequester() }
    val ready = !list.isNullOrEmpty()
    LaunchedEffect(ready) { if (ready) runCatching { main.requestFocus() } }
    Row(Modifier.fillMaxSize()) {
        Column(
            Modifier.width(272.dp).fillMaxHeight().padding(start = Space.xl, top = 27.dp, bottom = 27.dp),
            verticalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            Cover(art, 208.dp, round = 14.dp, circle = circle)
            T(title, Modifier.padding(top = Space.xs), Kit.t.title, lines = 2)
            if (!sub.isNullOrBlank()) T(sub, style = Kit.t.sub, color = Kit.c.sub, lines = 2)
            if (ready) {
                Action(stringResource(R.string.play), {
                    g.deck.play(list, 0, from)
                }, Modifier.focusRequester(main), Icons.PlayFill, main = true)
                Action(stringResource(R.string.shuffle), { g.deck.play(list, 0, from, shuffle = true) }, icon = Icons.Shuffle)
            }
            action?.invoke()
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxHeight().focusRestorer(),
            contentPadding = PaddingValues(start = Space.l, end = Space.xl, top = 27.dp, bottom = 32.dp),
        ) {
            if (list == null) item { Busy() }
            itemsIndexed(list.orEmpty(), key = { i, t -> "$i${t.id.v}" }) { i, t ->
                Line(t, i + 1, now.track?.id == t.id, { g.deck.play(list.orEmpty(), i, from) })
            }
            tail()
        }
    }
}
