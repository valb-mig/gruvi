package gruvi.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import gruvi.infra.media.Deck
import gruvi.ui.Flash
import gruvi.ui.LocalGraph
import gruvi.ui.LocalShell
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Ease
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Seek
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.wheel(
    deck: Deck,
    onLevel: (Int) -> Unit = {},
): Modifier =
    onPointerEvent(PointerEventType.Scroll) { e ->
        val dy = e.changes.firstOrNull()?.scrollDelta?.y ?: 0f
        if (dy != 0f) {
            val v = (deck.now.value.volume - (dy * 5).toInt()).coerceIn(0, 100)
            deck.volume(v)
            onLevel(v)
        }
    }

@Composable
private fun level(): Int {
    val deck = LocalGraph.current.deck
    val v by remember { deck.now.map { it.volume }.distinctUntilChanged() }.collectAsState(deck.now.value.volume)
    return v
}

@Composable
fun Level(modifier: Modifier = Modifier) {
    val g = LocalGraph.current
    Seek(level().toLong(), 100, { g.deck.volume(it.toInt()) }, modifier)
}

@Composable
fun Mute(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    glyph: Dp = 20.dp,
) {
    val g = LocalGraph.current
    val shell = LocalShell.current
    val v = level()
    var last by remember { mutableIntStateOf(60) }
    Btn(if (v == 0) Icons.Mute else Icons.Volume, {
        if (v == 0) {
            g.deck.volume(last)
            shell.flash = Flash(Flash.Kind.Level, last)
        } else {
            last = v
            g.deck.volume(0)
            shell.flash = Flash(Flash.Kind.Mute)
        }
    }, modifier, size = size, glyph = glyph, tint = Kit.c.sub)
}

@Composable
fun Volume() {
    val g = LocalGraph.current
    val hover = remember { MutableInteractionSource() }
    val on by hover.collectIsHoveredAsState()
    val k = animateFloatAsState(if (on) 1f else 0f, tween(220, easing = Ease), label = "volume")
    val bare by remember { derivedStateOf { k.value > 0f } }
    Box(Modifier.width(132.dp).hoverable(hover).wheel(g.deck), contentAlignment = Alignment.CenterStart) {
        if (bare) {
            Level(
                Modifier.padding(start = 44.dp).width(88.dp).graphicsLayer {
                    alpha = k.value
                    translationX = -(1 - k.value) * 16.dp.toPx()
                },
            )
        }
        Mute(Modifier.graphicsLayer { translationX = (1 - k.value) * 92.dp.toPx() })
    }
}
