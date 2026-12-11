package gruvi.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun Btn(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    glyph: Dp = 22.dp,
    tint: Color = Kit.c.text,
    bg: Color = Color.Transparent,
    enabled: Boolean = true,
    swap: Swap? = null,
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .tap(enabled = enabled, press = 0.88f, shape = CircleShape, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val ink = if (enabled) tint else Kit.c.faint
        if (swap == null) Glyph(icon, size = glyph, tint = ink) else Swapped(icon, swap, glyph, ink)
    }
}

@Composable
fun Fab(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    swap: Swap? = null,
) = Btn(icon, onClick, modifier, size, size * 0.42f, Kit.c.bg, Kit.c.text, swap = swap)

@Composable
fun Ghost(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Kit.c.sub,
    glyph: Dp = 20.dp,
) = Btn(icon, onClick, modifier, 36.dp, glyph, tint)

@Composable
fun Action(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    main: Boolean = false,
    bg: Color? = null,
) {
    val fg = if (main) Kit.c.bg else Kit.c.text
    Row(
        modifier
            .height(40.dp)
            .clip(RoundedCornerShape(50))
            .background(bg ?: if (main) Kit.c.text else Kit.c.raised)
            .tap(shape = CircleShape, onClick = onClick)
            .padding(horizontal = Space.l),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { Glyph(it, size = 18.dp, tint = fg) }
        T(label, style = Kit.t.strong, color = fg)
    }
}
