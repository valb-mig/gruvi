package gruvi.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.track.Track
import gruvi.ui.LocalGraph
import gruvi.ui.common.Top
import gruvi.ui.common.menu
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Ghost
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Line
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Radius
import kotlin.math.roundToInt

private val card = RoundedCornerShape(Radius.m)

private class Drag {
    var from by mutableIntStateOf(-1)
    var dy by mutableFloatStateOf(0f)
    var step by mutableFloatStateOf(1f)
    private var lo = 0
    private var hi = 0
    val to by derivedStateOf { if (from < 0) -1 else (from + (dy / step).roundToInt()).coerceIn(lo, hi) }

    fun start(
        i: Int,
        first: Int,
        last: Int,
    ) {
        lo = first
        hi = last
        dy = 0f
        from = i
    }

    fun end(): Pair<Int, Int>? {
        val r = (from to to).takeIf { from >= 0 && to != from }
        from = -1
        dy = 0f
        return r
    }
}

@UnstableApi
@Composable
fun QueuePage() {
    val g = LocalGraph.current
    val q by g.deck.queue.collectAsState()
    val now by g.deck.now.collectAsState()
    val drag = remember { Drag() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
        item { Top(stringResource(R.string.queue)) }
        if (q.isEmpty()) {
            item {
                Empty(Icons.Queue, stringResource(R.string.queue_empty), stringResource(R.string.home_empty_sub))
            }
        }
        itemsIndexed(q, key = { i, t -> "$i${t.id.v}" }) { i, t ->
            if (i > now.at) {
                Next(t, i, now.at + 1, q.lastIndex, drag)
            } else {
                Line(t.title, t.by, { g.deck.jump(i) }, art = t.art, active = i == now.at, long = menu(t))
            }
        }
    }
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
    val haptic = LocalHapticFeedback.current
    val lifted = drag.from == i
    val to = drag.to
    val shift =
        when {
            drag.from < 0 || lifted -> 0f
            drag.from < to && i in (drag.from + 1)..to -> -drag.step
            drag.from > to && i in to until drag.from -> drag.step
            else -> 0f
        }
    val move by animateFloatAsState(shift, tween(160), label = "shift")
    val span by rememberUpdatedState(first to last)
    val grab =
        remember(i) {
            Modifier.pointerInput(i) {
                detectDragGestures(
                    onDragStart = {
                        haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                        drag.start(i, span.first, span.second)
                    },
                    onDrag = { change, d ->
                        change.consume()
                        drag.dy += d.y
                    },
                    onDragEnd = {
                        drag.end()?.let { (a, b) ->
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            g.deck.move(a, b)
                        }
                    },
                    onDragCancel = { drag.end() },
                )
            }
        }
    val raised = Kit.c.raised
    Line(
        t.title,
        t.by,
        { g.deck.jump(i) },
        Modifier
            .zIndex(if (lifted) 1f else 0f)
            .onSizeChanged { drag.step = it.height.toFloat() }
            .graphicsLayer {
                translationY = if (lifted) drag.dy else move
                if (lifted) {
                    scaleX = 1.015f
                    scaleY = 1.015f
                    shadowElevation = 12.dp.toPx()
                    shape = card
                }
            }.background(if (lifted) raised else Color.Transparent, card),
        art = t.art,
        lead = {
            Box(Modifier.size(28.dp, 48.dp).then(grab), contentAlignment = Alignment.Center) {
                Glyph(Icons.Grip, size = 16.dp, tint = if (lifted) Kit.c.text else Kit.c.faint)
            }
        },
        trail = { Ghost(Icons.Close, { g.deck.drop(i) }) },
        long = menu(t),
    )
}
