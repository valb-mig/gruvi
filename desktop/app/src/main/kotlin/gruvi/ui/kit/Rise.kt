package gruvi.ui.kit

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val WINDOW = 900_000_000L

private val LocalEntry = staticCompositionLocalOf { 0L }

@Composable
fun Entry(content: @Composable () -> Unit) {
    val at = remember { System.nanoTime() }
    val k = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { animate(0f, 1f, animationSpec = tween(200)) { v, _ -> k.floatValue = v } }
    CompositionLocalProvider(LocalEntry provides at) {
        Box(Modifier.graphicsLayer { alpha = k.floatValue }) { content() }
    }
}

fun Modifier.rise(): Modifier = this then Rise

private data object Rise : ModifierNodeElement<Up>() {
    override fun create() = Up()

    override fun update(node: Up) = Unit
}

private class Up :
    Modifier.Node(),
    LayoutModifierNode,
    LayoutAwareModifierNode,
    CompositionLocalConsumerModifierNode {
    private var k by mutableFloatStateOf(1f)
    private var live by mutableStateOf(false)
    private var armed = false

    override fun onAttach() {
        armed = System.nanoTime() - currentValueOf(LocalEntry) < WINDOW
        live = armed
        k = if (armed) 0f else 1f
    }

    override fun onPlaced(coordinates: LayoutCoordinates) {
        if (!armed) return
        armed = false
        val y = coordinates.positionInRoot().y / currentValueOf(LocalDensity).density
        val wait = (y / 100f * 30f).toLong().coerceIn(0L, 240L)
        coroutineScope.launch {
            delay(wait)
            animate(0f, 1f, animationSpec = tween(260, easing = Ease)) { v, _ -> k = v }
            live = false
        }
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val p = measurable.measure(constraints)
        return layout(p.width, p.height) {
            if (live) {
                p.placeWithLayer(0, 0) {
                    alpha = k
                    translationY = (1f - k) * 8.dp.toPx()
                }
            } else {
                p.place(0, 0)
            }
        }
    }
}
