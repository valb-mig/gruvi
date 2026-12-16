package gruvi.ui.kit

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Modifier.ring(
    p: () -> Float?,
    ink: Color,
    base: Color,
    width: Dp = 2.dp,
): Modifier =
    drawWithContent {
        drawContent()
        val v = p() ?: return@drawWithContent
        val w = width.toPx()
        val at = Offset(w / 2, w / 2)
        val box = Size(size.width - w, size.height - w)
        drawArc(base, 0f, 360f, false, at, box, style = Stroke(w))
        drawArc(ink, -90f, 360f * v.coerceIn(0f, 1f), false, at, box, style = Stroke(w, cap = StrokeCap.Round))
    }
