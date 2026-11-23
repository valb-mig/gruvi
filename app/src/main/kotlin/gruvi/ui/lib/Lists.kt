package gruvi.ui.lib

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.event.Ctx.From
import gruvi.lib.Playlist
import gruvi.track.Track
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.Hero
import gruvi.ui.common.Plays
import gruvi.ui.common.Top
import gruvi.ui.common.TrackLine
import gruvi.ui.common.count
import gruvi.ui.common.current
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Ghost
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Option
import gruvi.ui.kit.Pad
import gruvi.ui.kit.span
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@UnstableApi
@Composable
private fun Tracks(
    title: String,
    flow: Flow<List<Track>>,
    from: From,
    back: Boolean,
    empty: @Composable () -> Unit,
    more: (@Composable () -> Unit)? = null,
    extra: (@Composable (Int, Track) -> Unit)? = null,
) {
    val g = LocalGraph.current
    val list by remember(flow) { flow }.collectAsState(null)
    val on = current()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
        item { Top(back = back, trail = { more?.invoke() }) }
        val l = list ?: return@LazyColumn
        item { Hero(title, "${count(R.plurals.songs, l.size)} · ${span(l.sumOf { it.ms ?: 0 })}") }
        if (l.isEmpty()) {
            item { empty() }
            return@LazyColumn
        }
        item { Plays({ g.deck.play(l, 0, from) }, { g.deck.play(l, 0, from, shuffle = true) }) }
        itemsIndexed(l, key = { i, t -> "$i${t.id.v}" }) { i, t ->
            TrackLine(t, from, t.id.v == on, { g.deck.play(l, i, from) }, extra = extra?.let { { it(i, t) } })
        }
    }
}

@UnstableApi
@Composable
fun Likes() {
    val g = LocalGraph.current
    Tracks(stringResource(R.string.likes), remember { g.lib.likes() }, From.Likes, back = false, empty = {
        Empty(Icons.Heart, stringResource(R.string.likes_empty), stringResource(R.string.likes_empty_sub))
    })
}

@UnstableApi
@Composable
fun Recent() {
    val g = LocalGraph.current
    Tracks(stringResource(R.string.recent), remember { g.lib.recent(200) }, From.Recent, back = true, empty = {
        Empty(Icons.History, stringResource(R.string.recent_empty), stringResource(R.string.home_empty_sub))
    })
}

@UnstableApi
@Composable
fun ListPage(k: Key.Playlist) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val sheets = LocalSheets.current
    val id = Playlist.Id(k.id)
    val name by remember(k.id) { g.lib.lists() }.collectAsState(null)
    val title = name?.firstOrNull { it.id == id }?.name ?: k.name
    Tracks(
        title,
        remember(k.id) { g.lib.list(id) },
        From.Playlist,
        back = true,
        empty = { Empty(Icons.ListAdd, stringResource(R.string.list_empty), stringResource(R.string.list_empty_sub)) },
        more = {
            Ghost(Icons.More, {
                sheets.open {
                    Option(Icons.Edit, stringResource(R.string.rename), {
                        sheets.open { Make(title) { n -> g.bg.launch { g.lib.rename(id, n) } } }
                    })
                    Option(Icons.Trash, stringResource(R.string.delete_list), {
                        g.bg.launch { g.lib.drop(id) }
                        sheets.close()
                        nav.back()
                    }, tone = Kit.c.bad)
                }
            }, tint = Kit.c.text)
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
