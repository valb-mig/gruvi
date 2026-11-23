package gruvi.ui.kit

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Modifier.tap(
    enabled: Boolean = true,
    press: Float = 0.96f,
    long: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier =
    composed {
        val src = remember { MutableInteractionSource() }
        val down by src.collectIsPressedAsState()
        val k by animateFloatAsState(if (down) press else 1f, tween(90), label = "tap")
        graphicsLayer {
            scaleX = k
            scaleY = k
        }.combinedClickable(
            interactionSource = src,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onLongClick = long,
            onClick = onClick,
        )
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
