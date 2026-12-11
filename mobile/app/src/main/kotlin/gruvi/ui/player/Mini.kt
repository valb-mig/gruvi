package gruvi.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import gruvi.app.Deck
import gruvi.track.Track
import gruvi.ui.LocalGraph
import gruvi.ui.common.calm
import gruvi.ui.common.label
import gruvi.ui.common.position
import gruvi.ui.common.tone
import gruvi.ui.kit.Act
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Cover
import gruvi.ui.kit.Dot
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Space
import gruvi.ui.kit.Swipe
import gruvi.ui.kit.T
import gruvi.ui.kit.tap

@UnstableApi
@Composable
fun Mini(open: () -> Unit) {
    val g = LocalGraph.current
    val now by g.deck.now.collectAsState()
    val t = now.track ?: return
    Swipe(
        Modifier.padding(horizontal = Space.s),
        left = Act(Icons.NextFill, g.deck::next),
        right = Act(Icons.PrevFill, g.deck::prev),
        fill = Color.Transparent,
    ) { Body(t, now, open) }
}

@UnstableApi
@Composable
private fun Body(
    t: Track,
    now: Deck.Now,
    open: () -> Unit,
) {
    val g = LocalGraph.current
    val health by g.health.state.collectAsState()
    val pos by position(g.deck, 1_000)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.l))
            .background(Kit.c.raised)
            .tap(press = 0.98f, onClick = open),
    ) {
        Row(
            Modifier.padding(start = Space.s, end = Space.xs, top = Space.s, bottom = Space.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Cover(t.art, 40.dp)
            Column(Modifier.weight(1f)) {
                T(t.title, style = Kit.t.strong)
                if (calm(health)) {
                    T(t.by, style = Kit.t.sub, color = Kit.c.sub)
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Dot(tone(health), 6)
                        T(label(health), style = Kit.t.tiny, color = tone(health))
                    }
                }
            }
            Btn(if (now.playing) Icons.PauseFill else Icons.PlayFill, g.deck::toggle, glyph = 22.dp)
            Btn(Icons.NextFill, g.deck::next, glyph = 20.dp)
        }
        Box(
            Modifier
                .fillMaxWidth(if (now.len > 0) (pos.toFloat() / now.len).coerceIn(0f, 1f) else 0f)
                .height(2.dp)
                .background(Kit.c.text),
        )
    }
}
