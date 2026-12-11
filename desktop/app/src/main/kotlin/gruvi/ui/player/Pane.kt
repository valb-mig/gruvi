package gruvi.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import gruvi.ui.LocalGraph
import gruvi.ui.LocalShell
import gruvi.ui.Side
import gruvi.ui.common.Top
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Space
import gruvi.ui.kit.tint
import gruvi.ui.res.R
import gruvi.ui.res.lyrics
import gruvi.ui.res.nothing
import org.jetbrains.compose.resources.stringResource

@Composable
fun Pane(s: Side) {
    val shell = LocalShell.current
    when (s) {
        Side.Queue -> QueuePage { shell.side = null }
        Side.Words -> Lyrics { shell.side = null }
    }
}

@Composable
private fun Lyrics(close: () -> Unit) {
    val g = LocalGraph.current
    val now by g.deck.now.collectAsState()
    val tone = tint(now.track?.art)?.let { Color(it.light) } ?: Kit.c.text
    Column(Modifier.fillMaxSize().background(Kit.c.bg)) {
        Top(stringResource(R.string.lyrics), back = false, trail = { Btn(Icons.Close, close) })
        Box(Modifier.weight(1f).padding(horizontal = Space.l)) {
            now.track?.let { Words(it, color = tone) } ?: Empty(Icons.Mic, stringResource(R.string.nothing), "")
        }
    }
}
