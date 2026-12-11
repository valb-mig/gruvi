package gruvi.ui.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

class Act(
    val icon: ImageVector,
    val run: () -> Unit,
)

private val REACH = 72.dp

@Composable
fun Swipe(
    modifier: Modifier = Modifier,
    left: Act? = null,
    right: Act? = null,
    fill: Color = Kit.c.raised,
    content: @Composable () -> Unit,
) {
    val x = remember { Animatable(0f) }
    var raw by remember { mutableFloatStateOf(0f) }
    var armed by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val reach = with(LocalDensity.current) { REACH.toPx() }
    val scope = rememberCoroutineScope()
    val toLeft by rememberUpdatedState(left)
    val toRight by rememberUpdatedState(right)
    val drag =
        rememberDraggableState { d ->
            raw = (raw + d).coerceIn(if (toLeft != null) -Float.MAX_VALUE else 0f, if (toRight != null) Float.MAX_VALUE else 0f)
            val far = abs(raw) >= reach
            if (far != armed) {
                armed = far
                if (far) haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
            }
            scope.launch { x.snapTo(damp(raw, reach)) }
        }
    Box(
        modifier.draggable(drag, Orientation.Horizontal, onDragStopped = {
            val v = raw
            raw = 0f
            if (armed) {
                armed = false
                (if (v < 0) toLeft else toRight)?.run?.invoke()
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            }
            x.animateTo(0f, spring(0.7f, Spring.StiffnessMediumLow))
        }),
    ) {
        Box(
            Modifier.matchParentSize().drawBehind {
                val v = x.value
                if (v == 0f) return@drawBehind
                val w = abs(v)
                drawRoundRect(fill, Offset(if (v < 0) size.width - w else 0f, 0f), Size(w, size.height), CornerRadius(Radius.m.toPx()))
            },
        )
        left?.let { Mark(it.icon, Alignment.CenterEnd, -1f, x, reach, armed) }
        right?.let { Mark(it.icon, Alignment.CenterStart, 1f, x, reach, armed) }
        Box(Modifier.graphicsLayer { translationX = x.value }) { content() }
    }
}

@Composable
private fun BoxScope.Mark(
    icon: ImageVector,
    align: Alignment,
    side: Float,
    x: Animatable<Float, *>,
    reach: Float,
    armed: Boolean,
) {
    val pop by animateFloatAsState(if (armed) 1.2f else 1f, spring(0.4f, Spring.StiffnessMedium), label = "pop")
    Glyph(
        icon,
        Modifier.align(align).padding(horizontal = Space.xl).graphicsLayer {
            val k = (x.value * side / reach).coerceIn(0f, 1f)
            alpha = k
            scaleX = (0.6f + 0.4f * k) * pop
            scaleY = scaleX
        },
        tint = if (armed) Kit.c.text else Kit.c.sub,
    )
}

private fun damp(
    v: Float,
    reach: Float,
): Float {
    val a = abs(v)
    return sign(v) * if (a <= reach) a else reach + (a - reach) * 0.3f
}
