package gruvi.ui.player

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.ui.LocalGraph
import gruvi.ui.common.Top
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Ghost
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Line
import gruvi.ui.kit.Pad

@UnstableApi
@Composable
fun QueuePage() {
    val g = LocalGraph.current
    val q by g.deck.queue.collectAsState()
    val now by g.deck.now.collectAsState()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
        item { Top(stringResource(R.string.queue)) }
        if (q.isEmpty()) {
            item {
                Empty(Icons.Queue, stringResource(R.string.queue_empty), stringResource(R.string.home_empty_sub))
            }
        }
        itemsIndexed(q, key = { i, t -> "$i${t.id.v}" }) { i, t ->
            Line(
                t.title,
                t.by,
                { g.deck.jump(i) },
                art = t.art,
                active = i == now.at,
                trail = { if (i != now.at) Ghost(Icons.Close, { g.deck.drop(i) }) },
            )
        }
    }
}
