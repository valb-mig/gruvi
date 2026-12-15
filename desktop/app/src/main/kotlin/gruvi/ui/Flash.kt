package gruvi.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import gruvi.ui.kit.Ease
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class Flash(
    val kind: Kind,
    val level: Int = 0,
) {
    enum class Kind { Play, Pause, Level, Mute }
}

@Composable
fun Blink(shell: Shell) {
    val f = shell.flash ?: return
    val a = remember { Animatable(0f) }
    val s = remember { Animatable(1f) }
    LaunchedEffect(f) {
        if (f.kind == Flash.Kind.Level) {
            if (a.value < 1f) {
                if (a.value == 0f) s.snapTo(0.86f)
                coroutineScope {
                    launch { s.animateTo(1f, tween(160, easing = Ease)) }
                    a.animateTo(1f, tween(120))
                }
            }
            delay(700)
            coroutineScope {
                launch { s.animateTo(0.96f, tween(250)) }
                a.animateTo(0f, tween(250))
            }
        } else {
            a.snapTo(0f)
            s.snapTo(0.8f)
            coroutineScope {
                launch { s.animateTo(1f, tween(120, easing = Ease)) }
                a.animateTo(1f, tween(120))
            }
            coroutineScope {
                launch { s.animateTo(1.4f, tween(450, easing = Ease)) }
                a.animateTo(0f, tween(450))
            }
        }
        shell.flash = null
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val look =
            Modifier.graphicsLayer {
                alpha = a.value
                scaleX = s.value
                scaleY = s.value
            }
        when (f.kind) {
            Flash.Kind.Level -> Level(f.level, look)
            Flash.Kind.Play -> Ring(Icons.PlayFill, look)
            Flash.Kind.Pause -> Ring(Icons.PauseFill, look)
            Flash.Kind.Mute -> Ring(Icons.Mute, look)
        }
    }
}

@Composable
private fun Ring(
    icon: ImageVector,
    modifier: Modifier,
) {
    Box(modifier.size(88.dp).clip(CircleShape).background(Kit.c.raised), contentAlignment = Alignment.Center) {
        Glyph(icon, size = 36.dp, tint = Kit.c.text)
    }
}

@Composable
private fun Level(
    v: Int,
    modifier: Modifier,
) {
    val k = animateFloatAsState(v / 100f, tween(120), label = "level")
    val rest = Kit.c.text.copy(alpha = 0.16f)
    val fill = Kit.c.text
    Row(
        modifier
            .height(52.dp)
            .clip(RoundedCornerShape(50))
            .background(Kit.c.raised)
            .padding(horizontal = Space.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Glyph(if (v == 0) Icons.Mute else Icons.Volume, size = 24.dp, tint = Kit.c.text)
        Box(
            Modifier.size(112.dp, 4.dp).drawBehind {
                val y = size.height / 2
                drawLine(rest, Offset(0f, y), Offset(size.width, y), size.height, StrokeCap.Round)
                if (k.value > 0f) drawLine(fill, Offset(0f, y), Offset(size.width * k.value, y), size.height, StrokeCap.Round)
            },
        )
        T(
            "$v",
            Modifier.width(24.dp),
            style = Kit.t.sub.copy(fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, fontFeatureSettings = "tnum"),
            color = Kit.c.sub,
        )
    }
}
