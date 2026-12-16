package gruvi.ui.kit

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun <K> Pill(
    options: List<Pair<K, String>>,
    on: K,
    pick: (K) -> Unit,
    modifier: Modifier = Modifier,
    mark: K = on,
    fill: Boolean = false,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(Kit.c.raised)
            .padding(3.dp),
    ) {
        options.forEach { (k, label) ->
            val sel = k == on
            Row(
                Modifier
                    .then(if (fill) Modifier.weight(1f) else Modifier)
                    .clip(RoundedCornerShape(50))
                    .background(if (sel) Kit.c.line else Color.Transparent)
                    .tap(press = 0.94f) { pick(k) }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                if (k == mark) Dot(Kit.c.text)
                T(
                    label,
                    style = Kit.t.strong.copy(fontSize = Kit.t.sub.fontSize),
                    color = if (sel) Kit.c.text else Kit.c.sub,
                )
            }
        }
    }
}

@Composable
fun Dot(color: Color, size: Int = 5) {
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
fun Chip(
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tone: Color = Kit.c.sub,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(Kit.c.raised)
            .then(if (onClick != null) Modifier.tap(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        icon?.let { Glyph(it, size = 14.dp, tint = tone) } ?: Dot(tone, 6)
        T(label, style = Kit.t.tiny, color = tone)
    }
}

@Composable
fun Rule(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(0.5.dp)
            .background(Kit.c.line),
    )
}

@Composable
fun Empty(
    icon: ImageVector,
    title: String,
    sub: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Space.xxl, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Glyph(icon, size = 36.dp, tint = Kit.c.faint)
        T(title, style = Kit.t.head, align = TextAlign.Center, lines = 2)
        T(sub, style = Kit.t.sub, color = Kit.c.sub, align = TextAlign.Center, lines = 3)
        action?.let {
            Box(Modifier.padding(top = Space.m)) { it() }
        }
    }
}

@Composable
fun Busy(modifier: Modifier = Modifier) {
    val pulse = rememberInfiniteTransition(label = "busy")
    val a by pulse.animateFloat(0.25f, 1f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "a")
    Box(
        modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(Icons.Wave, Modifier.alpha(a), size = 28.dp, tint = Kit.c.sub)
    }
}

@Composable
fun Bar(
    p: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .padding(vertical = Space.xs)
            .fillMaxWidth()
            .height(3.dp)
            .clip(RoundedCornerShape(50))
            .background(Kit.c.line),
    ) {
        Box(Modifier.fillMaxWidth(p.coerceIn(0f, 1f)).fillMaxHeight().background(Kit.c.text))
    }
}
