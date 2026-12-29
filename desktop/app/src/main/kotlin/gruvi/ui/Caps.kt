package gruvi.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import gruvi.infra.win.Area
import gruvi.infra.win.Part
import gruvi.infra.win.Zone
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.res.R
import gruvi.ui.res.close
import gruvi.ui.res.maximize
import gruvi.ui.res.minimize
import gruvi.ui.res.restore
import org.jetbrains.compose.resources.stringResource

val LocalZone = staticCompositionLocalOf<Zone?> { null }
val BAR = 60.dp
val STRIP = 24.dp
private val CAP = 46.dp

@Composable
fun caps() = if (LocalZone.current == null) 0.dp else CAP * 3

@Composable
fun Modifier.solid(name: String): Modifier {
    val zone = LocalZone.current ?: return this
    return onGloballyPositioned {
        val b = it.boundsInRoot()
        zone.solid(name, Area(b.left, b.top, b.right, b.bottom))
    }
}

@Composable
fun Caps(
    modifier: Modifier = Modifier,
    covered: Boolean,
    still: Boolean,
) {
    val zone = LocalZone.current ?: return
    val hot by zone.hot.collectAsState()
    val zoomed by zone.zoomed.collectAsState()
    val density = LocalDensity.current
    val shown by animateFloatAsState(if (still && hot == Part.Body) 0f else 1f, tween(500), label = "caps")
    SideEffect {
        with(density) {
            zone.height = BAR.toPx()
            zone.button = CAP.toPx()
            zone.strip = if (covered) STRIP.toPx() else 0f
        }
    }
    Row(modifier.height(BAR).graphicsLayer { alpha = shown }) {
        Cap(Icons.Minus, stringResource(R.string.minimize), hot == Part.Min)
        if (zoomed) {
            Cap(Icons.Restore, stringResource(R.string.restore), hot == Part.Max)
        } else {
            Cap(Icons.Square, stringResource(R.string.maximize), hot == Part.Max)
        }
        Cap(Icons.Close, stringResource(R.string.close), hot == Part.Close, Kit.c.bad)
    }
}

@Composable
private fun Cap(
    icon: ImageVector,
    label: String,
    hot: Boolean,
    fill: Color = Kit.c.raised,
) {
    val bg by animateColorAsState(if (hot) fill else fill.copy(alpha = 0f), tween(120), label = "cap")
    Box(
        Modifier
            .width(CAP)
            .fillMaxHeight()
            .background(bg)
            .semantics {
                role = Role.Button
                contentDescription = label
            },
        contentAlignment = Alignment.Center,
    ) {
        Glyph(icon, size = 16.dp, tint = if (hot) Kit.c.text else Kit.c.sub)
    }
}
