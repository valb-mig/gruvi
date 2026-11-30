package gruvi.ui.player

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import gruvi.ui.LocalGraph
import gruvi.ui.common.Top
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Ghost
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Line
import gruvi.ui.kit.Pad
import gruvi.ui.res.R
import gruvi.ui.res.home_empty_sub
import gruvi.ui.res.queue
import gruvi.ui.res.queue_empty
import org.jetbrains.compose.resources.stringResource

@Composable
fun QueuePage(close: (() -> Unit)? = null) {
    val g = LocalGraph.current
    val q by g.deck.queue.collectAsState()
    val now by g.deck.now.collectAsState()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
        item { Top(stringResource(R.string.queue), back = close == null, trail = close?.let { c -> { Btn(Icons.Close, c) } }) }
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
