package gruvi.tv.ui.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

fun Modifier.tap(
    round: Dp = Radius.l,
    grow: Float = 1.05f,
    onHold: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier =
    combinedClickable(
        interactionSource = null,
        indication = Glow(round, grow),
        role = Role.Button,
        onLongClick = onHold,
        onClick = onClick,
    )

data class Glow(
    val round: Dp,
    val grow: Float,
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = Ring(interactionSource, round, grow)
}

private class Ring(
    private val src: InteractionSource,
    private val round: Dp,
    private val grow: Float,
) : Modifier.Node(),
    DrawModifierNode {
    private val lit = Animatable(0f)
    private val press = Animatable(1f)

    override fun onAttach() {
        coroutineScope.launch {
            src.interactions.collect { i ->
                when (i) {
                    is FocusInteraction.Focus -> launch { lit.animateTo(1f, tween(110)) }
                    is FocusInteraction.Unfocus -> launch { lit.animateTo(0f, tween(110)) }
                    is PressInteraction.Press -> launch { press.animateTo(0.96f, tween(70)) }
                    is PressInteraction.Release, is PressInteraction.Cancel -> launch { press.animateTo(1f, tween(90)) }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        val k = lit.value
        val by = (1f + (grow - 1f) * k) * press.value
        val r = CornerRadius(round.toPx())
        scale(by) {
            if (k > 0f) drawRoundRect(Color.White.copy(alpha = 0.12f * k), cornerRadius = r)
            this@draw.drawContent()
            if (k > 0f) drawRoundRect(Color.White.copy(alpha = k), cornerRadius = r, style = Stroke(2.dp.toPx()))
        }
    }
}

@Composable
fun T(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Kit.t.body,
    color: Color = Kit.c.text,
    lines: Int = 1,
    align: TextAlign? = null,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = color, textAlign = align ?: TextAlign.Unspecified),
        maxLines = lines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun Glyph(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    tint: Color = Kit.c.text,
) {
    Image(icon, null, modifier.size(size), colorFilter = ColorFilter.tint(tint))
}
