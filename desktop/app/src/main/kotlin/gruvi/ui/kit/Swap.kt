package gruvi.ui.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp

enum class Swap { Turn, Pop }

private val spring = CubicBezierEasing(0.34f, 1.4f, 0.64f, 1f)

@Composable
internal fun Swapped(
    icon: ImageVector,
    swap: Swap,
    size: Dp,
    tint: Color,
) {
    var now by remember { mutableStateOf(icon) }
    var old by remember { mutableStateOf<ImageVector?>(null) }
    val k = remember { Animatable(1f) }
    LaunchedEffect(icon) {
        if (icon == now) return@LaunchedEffect
        when (swap) {
            Swap.Turn -> {
                old = now
                now = icon
                k.snapTo(0f)
                k.animateTo(1f, tween(220, easing = spring))
                old = null
            }
            Swap.Pop -> {
                now = icon
                k.animateTo(
                    1f,
                    keyframes {
                        durationMillis = 320
                        1.28f at 130
                    },
                )
            }
        }
    }
    Box(contentAlignment = Alignment.Center) {
        old?.let {
            Glyph(
                it,
                Modifier.graphicsLayer {
                    val v = k.value.coerceIn(0f, 1f)
                    alpha = 1f - v
                    rotationZ = 90f * v
                    scaleX = 1f - 0.4f * v
                    scaleY = scaleX
                },
                size,
                tint,
            )
        }
        Glyph(
            now,
            Modifier.graphicsLayer {
                val v = k.value
                if (swap == Swap.Turn) {
                    alpha = v.coerceIn(0f, 1f)
                    rotationZ = -90f * (1f - v)
                    scaleX = 0.6f + 0.4f * v
                } else {
                    scaleX = v
                }
                scaleY = scaleX
            },
            size,
            tint,
        )
    }
}
