package gruvi.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.track.Track
import gruvi.ui.LocalGraph
import gruvi.ui.common.Drag
import gruvi.ui.common.Find
import gruvi.ui.common.Top
import gruvi.ui.common.grab
import gruvi.ui.common.lift
import gruvi.ui.common.menu
import gruvi.ui.kit.Bare
import gruvi.ui.kit.Bones
import gruvi.ui.kit.Ghost
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Hollow
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Line
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.tap

private val card = RoundedCornerShape(Radius.m)
private val GRIP = DpSize(28.dp, 48.dp)
private const val PAST = 0.45f
private const val RECENT = 3

@UnstableApi
@Composable
fun QueuePage() {
    val g = LocalGraph.current
    val q by g.deck.queue.collectAsState()
    val now by g.deck.now.collectAsState()
    val drag = remember { Drag() }
    var all by remember { mutableStateOf(false) }
    val at = now.at.coerceAtMost(q.lastIndex)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
        item { Top(stringResource(R.string.queue)) }
        if (q.isEmpty()) {
            item {
                Hollow(Bare.Queue, Bones.Rows, stringResource(R.string.queue_empty), stringResource(R.string.home_empty_sub)) { Find() }
            }
        }
        if (at > 0) {
            val from = if (all) 0 else (at - RECENT).coerceAtLeast(0)
            item {
                Label(stringResource(R.string.queue_past)) {
                    if (at > RECENT) {
                        val text = if (all) stringResource(R.string.past_less) else stringResource(R.string.past_more, from)
                        T(text, Modifier.tap { all = !all }.padding(vertical = Space.xs), style = Kit.t.sub, color = Kit.c.faint)
                    }
                }
            }
            itemsIndexed(q.subList(from, at), key = { j, t -> "p${from + j}${t.id.v}" }) { j, t ->
                Line(t.title, t.by, {
                    g.deck.jump(from + j)
                }, Modifier.alpha(PAST), art = t.art, lead = { Gap() }, trail = { More(t) }, long = menu(t))
            }
        }
        q.getOrNull(at)?.let { t ->
            item(key = "c$at${t.id.v}") {
                Line(t.title, t.by, { g.deck.jump(at) }, art = t.art, active = true, lead = { Gap() }, trail = { More(t) }, long = menu(t))
            }
        }
        if (at < q.lastIndex) {
            item { Label(stringResource(R.string.up_next)) }
            itemsIndexed(q.drop(at + 1), key = { j, t -> "n${at + 1 + j}${t.id.v}" }) { j, t ->
                Next(t, at + 1 + j, at + 1, q.lastIndex, drag)
            }
        }
    }
}

@Composable
private fun Label(
    text: String,
    end: @Composable () -> Unit = {},
) = Row(
    Modifier.fillMaxWidth().padding(start = Space.l, end = Space.l, top = Space.l, bottom = Space.s),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
) {
    T(text, style = Kit.t.sub.copy(fontWeight = FontWeight.SemiBold), color = Kit.c.sub)
    end()
}

@UnstableApi
@Composable
private fun Next(
    t: Track,
    i: Int,
    first: Int,
    last: Int,
    drag: Drag,
) {
    val g = LocalGraph.current
    val lifted = drag.from == i
    Line(
        t.title,
        t.by,
        { g.deck.jump(i) },
        Modifier.lift(drag, i),
        art = t.art,
        lead = {
            Box(Modifier.size(GRIP).grab(drag, i, first, last) { a, b -> g.deck.move(a, b) }, contentAlignment = Alignment.Center) {
                Glyph(Icons.Grip, size = 16.dp, tint = if (lifted) Kit.c.text else Kit.c.faint)
            }
        },
        trail = {
            Row {
                Ghost(Icons.Close, { g.deck.drop(i) })
                More(t)
            }
        },
        long = menu(t),
    )
}

@UnstableApi
@Composable
private fun More(t: Track) = Ghost(Icons.More, menu(t))

@Composable
private fun Gap() = Spacer(Modifier.size(GRIP))
