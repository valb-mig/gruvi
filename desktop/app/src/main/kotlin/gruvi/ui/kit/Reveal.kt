package gruvi.ui.kit

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

@Composable
fun MutableInteractionSource.shown(): State<Float> {
    val on by collectIsHoveredAsState()
    return animateFloatAsState(if (on) 1f else 0f, tween(200, easing = Ease), label = "shown")
}

fun Modifier.reveal(k: State<Float>): Modifier =
    graphicsLayer {
        alpha = k.value
        translationY = (1f - k.value) * 4.dp.toPx()
    }

fun Modifier.shade(k: State<Float>): Modifier =
    drawBehind {
        drawRoundRect(glass.copy(alpha = glass.alpha * k.value), cornerRadius = CornerRadius(Radius.m.toPx()))
    }
