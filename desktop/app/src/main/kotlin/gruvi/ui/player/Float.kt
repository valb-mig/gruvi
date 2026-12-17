package gruvi.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import gruvi.ui.LocalGraph
import gruvi.ui.common.position
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Cover
import gruvi.ui.kit.Fab
import gruvi.ui.kit.Haze
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Seek
import gruvi.ui.kit.Space
import gruvi.ui.kit.Swap
import gruvi.ui.kit.T
import gruvi.ui.kit.tap
import gruvi.ui.res.R
import gruvi.ui.res.nothing
import org.jetbrains.compose.resources.stringResource

@Composable
fun Float(
    open: () -> Unit,
    close: () -> Unit,
) {
    val g = LocalGraph.current
    val now by g.deck.now.collectAsState()
    val pos by position(g.deck, 1_000)
    val t = now.track
    val hover = remember { MutableInteractionSource() }
    val on by hover.collectIsHoveredAsState()
    val near = animateFloatAsState(if (on) 1f else 0f, tween(150), label = "near")
    val lit = animateFloatAsState(if (now.playing) 1f else 0.35f, tween(300), label = "lit")
    val shown by remember { derivedStateOf { near.value > 0f } }
    val shade = Kit.c.scrim
    Box(
        Modifier
            .fillMaxSize()
            .background(Kit.c.bg)
            .hoverable(hover)
            .wheel(g.deck),
    ) {
        Haze(t?.art, Modifier.graphicsLayer { alpha = lit.value }, veil = false)
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0.15f to Color.Transparent, 1f to shade)))
        Row(
            Modifier.fillMaxSize().padding(Space.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Cover(t?.art, 80.dp, Modifier.tap(press = 0.98f, onClick = open), round = Radius.m)
            Column(Modifier.weight(1f)) {
                Column(Modifier.tap(press = 0.98f, lit = false, onClick = open)) {
                    T(t?.title ?: stringResource(R.string.nothing), style = Kit.t.strong.copy(fontWeight = FontWeight.Bold))
                    t?.let { T(it.by, style = Kit.t.sub, color = Kit.c.text.copy(alpha = 0.72f)) }
                }
                Row(
                    Modifier.padding(top = Space.xs).offset(x = (-7).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Btn(Icons.PrevFill, g.deck::prev, size = 30.dp, glyph = 16.dp)
                    Fab(if (now.playing) Icons.PauseFill else Icons.PlayFill, g.deck::toggle, size = 32.dp, swap = Swap.Turn)
                    Btn(Icons.NextFill, g.deck::next, size = 30.dp, glyph = 16.dp)
                }
            }
        }
        if (shown) {
            Btn(
                Icons.Close,
                close,
                Modifier.align(Alignment.TopEnd).padding(Space.s).graphicsLayer { alpha = near.value },
                size = 24.dp,
                glyph = 13.dp,
                bg = shade,
            )
        }
        Seek(pos, now.len, g.deck::seek, Modifier.align(Alignment.BottomCenter), bare = true)
    }
}
