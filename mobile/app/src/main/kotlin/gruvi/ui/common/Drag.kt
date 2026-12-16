package gruvi.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Radius
import kotlin.math.roundToInt

private val card = RoundedCornerShape(Radius.m)

@Stable
class Drag {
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

@Composable
fun Modifier.lift(
    drag: Drag,
    i: Int,
): Modifier {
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
    val raised = Kit.c.raised
    return zIndex(if (lifted) 1f else 0f)
        .onSizeChanged { drag.step = it.height.toFloat() }
        .graphicsLayer {
            translationY = if (lifted) drag.dy else move
            if (lifted) {
                scaleX = 1.015f
                scaleY = 1.015f
                shadowElevation = 12.dp.toPx()
                shape = card
            }
        }.background(if (lifted) raised else Color.Transparent, card)
}

@Composable
fun Modifier.grab(
    drag: Drag,
    i: Int,
    first: Int,
    last: Int,
    onMove: (Int, Int) -> Unit,
): Modifier {
    val haptic = LocalHapticFeedback.current
    val span by rememberUpdatedState(first to last)
    val go by rememberUpdatedState(onMove)
    return pointerInput(i) {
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
                    go(a, b)
                }
            },
            onDragCancel = { drag.end() },
        )
    }
}
