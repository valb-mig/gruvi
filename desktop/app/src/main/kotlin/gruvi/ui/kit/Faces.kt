package gruvi.ui.kit

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import gruvi.track.Art

@Composable
fun Faces(
    arts: List<Art?>,
    size: Dp = 32.dp,
    ring: Color = Kit.c.raised,
    modifier: Modifier = Modifier,
    onTap: ((Int) -> Unit)? = null,
) {
    Box(modifier) {
        arts.forEachIndexed { i, a ->
            val tap = onTap?.let { Modifier.tap(press = 0.94f, shape = CircleShape) { it(i) } } ?: Modifier
            Cover(a, size, Modifier.padding(start = size * 0.7f * i).border(2.dp, ring, CircleShape).then(tap), circle = true)
        }
    }
}
