package gruvi.ui.kit

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gruvi.track.Art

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
    BackHandler(on) { s.close() }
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
        modifier = Modifier.align(Alignment.BottomCenter),
        enter = slideInVertically(tween(220)) { it },
        exit = slideOutVertically(tween(180)) { it },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .clip(RoundedCornerShape(topStart = Radius.xl, topEnd = Radius.xl))
                .background(Kit.c.bg)
                .border(1.dp, frame, RoundedCornerShape(topStart = Radius.xl, topEnd = Radius.xl))
                .tap(press = 1f) {}
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = Space.s),
        ) {
            Box(
                Modifier
                    .padding(top = Space.s, bottom = Space.xs)
                    .align(Alignment.CenterHorizontally)
                    .size(36.dp, 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Kit.c.line),
            )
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
    key: String? = null,
) {
    val shape = RoundedCornerShape(Radius.m)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.s)
            .clip(shape)
            .tap(press = 0.985f, onClick = onClick)
            .padding(horizontal = Space.m, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        Glyph(icon, size = 20.dp, tint = if (tone == Kit.c.text) Kit.c.sub else tone)
        T(label, Modifier.weight(1f), style = Kit.t.body, color = tone)
        key?.let { T(it, style = Kit.t.tiny, color = Kit.c.faint) }
    }
}

@Composable
fun Head(
    art: Art?,
    title: String,
    sub: String? = null,
    label: String? = null,
    circle: Boolean = false,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        art?.let { Cover(it, 52.dp, round = Radius.m, circle = circle) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            label?.let { T(it, style = Kit.t.sub.copy(fontWeight = FontWeight.SemiBold), color = Kit.c.sub) }
            T(title, style = Kit.t.strong.copy(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold), lines = 2)
            sub?.let { T(it, style = Kit.t.sub, color = Kit.c.sub, lines = 2) }
        }
    }
}

@Composable
fun RowScope.Knob(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    on: Boolean = false,
) {
    val shape = RoundedCornerShape(Radius.l)
    Column(
        Modifier
            .weight(1f)
            .clip(shape)
            .background(if (on) veil else glass)
            .border(1.dp, frame, shape)
            .tap(press = 0.97f, onClick = onClick)
            .padding(horizontal = Space.xs, vertical = Space.m),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Glyph(icon, size = 22.dp, tint = Kit.c.text)
        T(label, style = Kit.t.sub.copy(fontWeight = FontWeight.SemiBold), align = TextAlign.Center)
    }
}
