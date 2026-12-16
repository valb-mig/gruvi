package gruvi.ui.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

fun Modifier.tap(
    enabled: Boolean = true,
    press: Float = 0.96f,
    long: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier =
    combinedClickable(
        interactionSource = null,
        indication = if (press < 1f) Press(press) else null,
        enabled = enabled,
        role = Role.Button,
        onLongClick = long,
        onClick = onClick,
    )

private data class Press(val k: Float) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = Squeeze(interactionSource, k)
}

private class Squeeze(
    private val src: InteractionSource,
    private val k: Float,
) : Modifier.Node(),
    DrawModifierNode {
    private val scale = Animatable(1f)

    override fun onAttach() {
        coroutineScope.launch {
            src.interactions.collect { i ->
                when (i) {
                    is PressInteraction.Press -> launch { scale.animateTo(k, tween(90)) }
                    is PressInteraction.Release, is PressInteraction.Cancel -> launch { scale.animateTo(1f, tween(90)) }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        val v = scale.value
        if (v == 1f) drawContent() else scale(v) { this@draw.drawContent() }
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
fun T(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle = Kit.t.body,
    color: Color = Kit.c.text,
    lines: Int = 1,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = color),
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
