package gruvi.ui.kit

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

@Composable
fun Flip(on: Boolean) {
    val k by animateFloatAsState(if (on) 1f else 0f, tween(180, easing = Ease), label = "flip")
    val off = Kit.c.faint
    val ink = Kit.c.text
    Box(Modifier.size(40.dp, 24.dp).clip(CircleShape).background(Kit.c.line), contentAlignment = Alignment.CenterStart) {
        Box(
            Modifier
                .padding(start = 4.dp)
                .graphicsLayer { translationX = k * 16.dp.toPx() }
                .size(16.dp)
                .drawBehind { drawCircle(lerp(off, ink, k)) },
        )
    }
}
