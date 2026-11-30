package gruvi.ui.kit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

@Stable
class Sheets {
    var body by mutableStateOf<(@Composable () -> Unit)?>(null)
        private set
    private var last: (@Composable () -> Unit)? = null

    fun open(c: @Composable () -> Unit) {
        last = c
        body = c
    }

    fun close() {
        body = null
    }

    internal fun shown() = body ?: last
}

val LocalSheets = staticCompositionLocalOf<Sheets> { error("sheets") }

@Composable
fun BoxScope.SheetHost(s: Sheets) {
    val on = s.body != null
    AnimatedVisibility(on, enter = fadeIn(tween(150)), exit = fadeOut(tween(150))) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .tap(press = 1f) { s.close() },
        )
    }
    AnimatedVisibility(
        on,
        modifier = Modifier.align(Alignment.Center),
        enter = fadeIn(tween(150)) + scaleIn(tween(180), initialScale = 0.96f),
        exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.96f),
    ) {
        Column(
            Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .clip(RoundedCornerShape(Radius.xl))
                .background(Kit.c.surface)
                .tap(press = 1f) {}
                .padding(vertical = Space.s),
        ) {
            s.shown()?.invoke()
        }
    }
}

@Composable
fun Option(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tone: Color = Kit.c.text,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .tap(press = 0.985f, onClick = onClick)
            .padding(horizontal = Space.xl, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        Glyph(icon, size = 20.dp, tint = tone)
        T(label, style = Kit.t.body, color = tone)
    }
}
