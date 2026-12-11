package gruvi.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.unit.dp
import gruvi.ui.LocalGraph
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Seek
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun Volume() {
    val g = LocalGraph.current
    val v by remember { g.deck.now.map { it.volume }.distinctUntilChanged() }.collectAsState(g.deck.now.value.volume)
    var last by remember { mutableIntStateOf(60) }
    val hover = remember { MutableInteractionSource() }
    val on by hover.collectIsHoveredAsState()
    val k by animateFloatAsState(if (on) 1f else 0f, tween(200), label = "volume")
    Row(
        Modifier
            .hoverable(hover)
            .onPointerEvent(PointerEventType.Scroll) { e ->
                val dy = e.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                if (dy != 0f) g.deck.volume(g.deck.now.value.volume - (dy * 5).toInt())
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Seek(v.toLong(), 100, { g.deck.volume(it.toInt()) }, Modifier.width(88.dp).graphicsLayer { alpha = k })
        Btn(if (v == 0) Icons.Mute else Icons.Volume, {
            if (v == 0) {
                g.deck.volume(last)
            } else {
                last = v
                g.deck.volume(0)
            }
        }, size = 40.dp, glyph = 20.dp, tint = Kit.c.sub)
    }
}
