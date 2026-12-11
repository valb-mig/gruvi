package gruvi.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import gruvi.ui.LocalGraph
import gruvi.ui.common.position
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Cover
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Space
import gruvi.ui.kit.Swap
import gruvi.ui.kit.T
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
    Column(
        Modifier
            .fillMaxSize()
            .background(Kit.c.raised),
    ) {
        Row(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(Space.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            Cover(t?.art, 64.dp)
            Column(Modifier.weight(1f)) {
                T(t?.title ?: stringResource(R.string.nothing), style = Kit.t.strong)
                t?.let { T(it.by, style = Kit.t.sub, color = Kit.c.sub) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Btn(Icons.PrevFill, g.deck::prev, size = 32.dp, glyph = 16.dp)
                    Btn(if (now.playing) Icons.PauseFill else Icons.PlayFill, g.deck::toggle, size = 36.dp, glyph = 20.dp, swap = Swap.Turn)
                    Btn(Icons.NextFill, g.deck::next, size = 32.dp, glyph = 16.dp)
                }
            }
            Column {
                Btn(Icons.Close, close, size = 28.dp, glyph = 14.dp, tint = Kit.c.sub)
                Btn(Icons.Expand, open, size = 28.dp, glyph = 14.dp, tint = Kit.c.sub)
            }
        }
        Box(
            Modifier
                .fillMaxWidth(if (now.len > 0) (pos.toFloat() / now.len).coerceIn(0f, 1f) else 0f)
                .height(2.dp)
                .background(Kit.c.text),
        )
    }
}
