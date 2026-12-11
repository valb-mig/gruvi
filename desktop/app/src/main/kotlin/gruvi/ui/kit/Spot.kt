package gruvi.ui.kit

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val fill = Color(0x17FFFCF5)

fun Modifier.spot(
    shape: Shape,
    bleed: Dp = 0.dp,
): Modifier = this then Spot(shape, bleed)

private data class Spot(
    val shape: Shape,
    val bleed: Dp,
) : ModifierNodeElement<Light>() {
    override fun create() = Light(shape, bleed)

    override fun update(node: Light) {
        node.shape = shape
        node.bleed = bleed
        node.invalidateDraw()
    }
}

private class Light(
    var shape: Shape,
    var bleed: Dp,
) : Modifier.Node(),
    DrawModifierNode,
    PointerInputModifierNode {
    private var k by mutableFloatStateOf(0f)
    private var at = Offset.Unspecified
    private var job: Job? = null

    private fun fade(to: Float) {
        job?.cancel()
        job = coroutineScope.launch { animate(k, to, animationSpec = tween(200, easing = Ease)) { v, _ -> k = v } }
    }

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize,
    ) {
        if (pass != PointerEventPass.Main) return
        when (pointerEvent.type) {
            PointerEventType.Enter -> fade(1f)
            PointerEventType.Exit -> fade(0f)
        }
        pointerEvent.changes.firstOrNull()?.let { at = it.position }
        if (k > 0f) invalidateDraw()
    }

    override fun onCancelPointerInput() = fade(0f)

    override fun onDetach() {
        k = 0f
        at = Offset.Unspecified
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val v = k
        if (v <= 0f || !at.isSpecified) return
        val b = bleed.toPx()
        val w = 1.dp.toPx()
        val box = Size(size.width + b * 2, size.height + b * 2)
        val c = at + Offset(b, b)
        translate(-b, -b) {
            val glow = Brush.radialGradient(listOf(fill, Color.Transparent), c, 180.dp.toPx())
            drawOutline(shape.createOutline(box, layoutDirection, this), glow, alpha = v)
            translate(w / 2, w / 2) {
                val edge = Brush.radialGradient(listOf(rim, Color.Transparent), c - Offset(w / 2, w / 2), 120.dp.toPx())
                val line = Size(box.width - w, box.height - w)
                drawOutline(shape.createOutline(line, layoutDirection, this), edge, alpha = v, style = Stroke(w))
            }
        }
    }
}
