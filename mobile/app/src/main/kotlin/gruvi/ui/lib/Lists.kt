package gruvi.ui.lib

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.media3.common.util.UnstableApi
import gruvi.app.Deck.Cue
import gruvi.app.R
import gruvi.event.Ctx.From
import gruvi.lib.Playlist
import gruvi.lib.Saves
import gruvi.mix.Discover
import gruvi.share.Pack
import gruvi.track.Track
import gruvi.track.covers
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.Plays
import gruvi.ui.common.Poster
import gruvi.ui.common.Save
import gruvi.ui.common.Stuck
import gruvi.ui.common.Top
import gruvi.ui.common.TrackLine
import gruvi.ui.common.current
import gruvi.ui.common.faces
import gruvi.ui.common.facts
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Ghost
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Option
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Space
import gruvi.ui.share.Scan
import gruvi.ui.share.send
import gruvi.util.soft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@UnstableApi
@Composable
private fun Tracks(
    title: String,
    flow: Flow<List<Track>>,
    from: From,
    back: Boolean,
    empty: @Composable () -> Unit,
    label: String? = null,
    more: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.(List<Track>) -> Unit)? = null,
    extra: (@Composable (Int, Track) -> Unit)? = null,
) {
    val g = LocalGraph.current
    val list by remember(flow) { flow }.collectAsState(null)
    val states by remember { g.saves.states() }.collectAsState(emptyMap())
    val on = current()
    val state = rememberLazyListState()
    val top: @Composable () -> Unit = { Top(back = back, trail = { more?.invoke() }) }
    Box(Modifier.fillMaxSize().background(Kit.c.bg)) {
        LazyColumn(Modifier.fillMaxSize(), state, contentPadding = Pad) {
            val l = list
            if (l == null) {
                item { top() }
                return@LazyColumn
            }
            item {
                Poster(
                    title,
                    l.covers(1).firstOrNull(),
                    facts(l),
                    top,
                    label = label,
                    faces = faces(l, from),
                    actions =
                    l.takeIf { it.isNotEmpty() }?.let {
                        {
                            Plays({
                                g.deck.play(l, 0, from)
                            }, { g.deck.play(l, 0, from, shuffle = true) }, Modifier.padding(top = Space.s)) {
                                actions?.invoke(this, l)
                            }
                        }
                    },
                )
            }
            if (l.isEmpty()) {
                item { empty() }
                return@LazyColumn
            }
            itemsIndexed(l, key = { i, t -> "$i${t.id.v}" }) { i, t ->
                TrackLine(
                    t,
                    from,
                    t.id.v == on,
                    { g.deck.play(l, i, from) },
                    n = i + 1,
                    saved = states[t.id] == Saves.State.Done,
                    cover = true,
                    extra = extra?.let { { it(i, t) } },
                )
            }
        }
        list?.takeIf { it.isNotEmpty() }?.let { l -> Stuck(state, title, l.covers()) { g.deck.play(l, 0, from) } }
    }
}

@UnstableApi
@Composable
fun Likes() {
    val g = LocalGraph.current
    Tracks(
        stringResource(R.string.likes),
        remember { g.lib.likes() },
        From.Likes,
        back = false,
        empty = { Empty(Icons.Heart, stringResource(R.string.likes_empty), stringResource(R.string.likes_empty_sub)) },
        actions = { Save(it) },
    )
}

@UnstableApi
@Composable
fun Recent() {
    val g = LocalGraph.current
    Tracks(stringResource(R.string.recent), remember { g.lib.recent(200) }, From.Recent, back = false, empty = {
        Empty(Icons.History, stringResource(R.string.recent_empty), stringResource(R.string.home_empty_sub))
    })
}

@UnstableApi
@Composable
fun Saved() {
    val g = LocalGraph.current
    val sheets = LocalSheets.current
    Tracks(
        stringResource(R.string.saved),
        remember { g.saves.done() },
        From.Saved,
        back = false,
        empty = { Empty(Icons.Download, stringResource(R.string.saved_empty), stringResource(R.string.saved_empty_sub)) },
        extra = { _, t ->
            Option(Icons.Trash, stringResource(R.string.undownload), {
                g.bg.launch { g.saves.drop(listOf(t)) }
                sheets.close()
            }, tone = Kit.c.bad)
        },
    )
}

@UnstableApi
@Composable
fun ListPage(k: Key.Playlist) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val sheets = LocalSheets.current
    val ctx = LocalContext.current
    val id = Playlist.Id(k.id)
    val name by remember(k.id) { g.lib.lists() }.collectAsState(null)
    val title = name?.firstOrNull { it.id == id }?.name ?: k.name
    val smart = { l: List<Track> ->
        g.bg.launch {
            val more = soft { g.chef.extend(l, (l.size / 3).coerceIn(3, 30)) }.orEmpty()
            val base = l.shuffled().map { Cue(it, From.Playlist) }
            val queue = Discover.weave(base, more.map { Cue(it, From.Smart, k.id.toString()) }, 3)
            withContext(Dispatchers.Main) { g.deck.cue(queue) }
        }
    }
    Tracks(
        title,
        remember(k.id) { g.lib.list(id) },
        From.Playlist,
        back = true,
        empty = { Empty(Icons.ListAdd, stringResource(R.string.list_empty), stringResource(R.string.list_empty_sub)) },
        label = stringResource(R.string.list_label),
        more = {
            Ghost(Icons.More, {
                sheets.open {
                    Option(Icons.Edit, stringResource(R.string.rename), {
                        sheets.open { Make(title) { n -> g.bg.launch { g.lib.rename(id, n) } } }
                    })
                    Option(Icons.Share, stringResource(R.string.export_file), {
                        g.bg.launch {
                            val p = Pack.Songs(title, g.lib.list(id).first())
                            withContext(Dispatchers.Main) { p.send(ctx, title) }
                        }
                        sheets.close()
                    })
                    Option(Icons.Qr, stringResource(R.string.show_qr), {
                        sheets.open { Scan { Pack.Songs(title, g.lib.list(id).first()) } }
                    })
                    Option(Icons.Trash, stringResource(R.string.delete_list), {
                        g.bg.launch { g.lib.drop(id) }
                        sheets.close()
                        nav.back()
                    }, tone = Kit.c.bad)
                }
            }, tint = Kit.c.text)
        },
        actions = { l ->
            Btn(Icons.Smart, { smart(l) }, bg = Kit.c.raised)
            Btn(Icons.Plus, { sheets.open { Extend(id, l) } }, bg = Kit.c.raised)
            Save(l)
        },
        extra = { i, _ ->
            Option(Icons.Trash, stringResource(R.string.remove_from_list), {
                g.bg.launch { g.lib.remove(id, i) }
                sheets.close()
            }, tone = Kit.c.bad)
            if (i > 0) {
                Option(Icons.PlayNext, stringResource(R.string.move_up), {
                    g.bg.launch { g.lib.move(id, i, i - 1) }
                    sheets.close()
                })
            }
        },
    )
}
