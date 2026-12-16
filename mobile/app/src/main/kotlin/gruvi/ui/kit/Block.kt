package gruvi.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val round = RoundedCornerShape(Radius.xl)
internal val glass = Color.White.copy(alpha = 0.05f)
internal val veil = Color.White.copy(alpha = 0.1f)
internal val frame = Color.White.copy(alpha = 0.14f)

@Composable
fun Block(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = round,
    back: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.clip(shape).tap(press = 0.98f, onClick = onClick)) {
        back()
        content()
    }
}

@Composable
fun BoxScope.Slate() =
    Box(
        Modifier
            .matchParentSize()
            .background(Brush.verticalGradient(0f to Kit.c.raised, 0.7f to Kit.c.bg))
            .grain(),
    )

@Composable
fun BoxScope.Clear() =
    Box(
        Modifier
            .matchParentSize()
            .background(glass)
            .border(1.dp, frame, round),
    )

@Composable
fun BoxScope.Edge(
    tone: Color,
    shape: Shape,
    width: Dp = 1.dp,
) = Box(Modifier.matchParentSize().border(width, tone, shape))

@Composable
fun BoxScope.Dash(round: Dp = Radius.xl) {
    val tone = Kit.c.line
    Box(
        Modifier.matchParentSize().drawBehind {
            val w = 1.5.dp.toPx()
            val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
            drawRoundRect(
                tone,
                Offset(w / 2, w / 2),
                Size(size.width - w, size.height - w),
                CornerRadius(round.toPx()),
                style = Stroke(w, pathEffect = dash),
            )
        },
    )
}

@Composable
fun BoxScope.Solid(shape: Shape) =
    Box(
        Modifier
            .matchParentSize()
            .background(Kit.c.raised, shape)
            .border(1.dp, frame, shape),
    )

@Composable
fun Pill(
    onClick: () -> Unit,
    onPlay: () -> Unit,
    text: String,
    modifier: Modifier = Modifier,
    lead: @Composable () -> Unit = {},
) {
    Block(onClick, modifier.widthIn(max = 520.dp).shadow(16.dp, CircleShape), CircleShape, back = { Solid(CircleShape) }) {
        Row(
            Modifier.padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            lead()
            T(text, Modifier.weight(1f, fill = false), style = Kit.t.strong.copy(fontWeight = FontWeight.Bold))
            Fab(Icons.Play, onPlay, size = 36.dp)
        }
    }
}
