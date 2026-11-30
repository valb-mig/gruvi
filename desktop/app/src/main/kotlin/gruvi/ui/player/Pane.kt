package gruvi.ui.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import gruvi.ui.LocalGraph
import gruvi.ui.LocalShell
import gruvi.ui.Side
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.res.R
import gruvi.ui.res.lyrics
import gruvi.ui.res.nothing
import org.jetbrains.compose.resources.stringResource

@Composable
fun Pane(s: Side) {
    val shell = LocalShell.current
    when (s) {
        Side.Queue -> QueuePage { shell.side = null }
        Side.Words -> Lyrics()
    }
}

@Composable
private fun Lyrics() {
    val g = LocalGraph.current
    val now by g.deck.now.collectAsState()
    Column(Modifier.fillMaxSize()) {
        T(stringResource(R.string.lyrics), Modifier.padding(Space.l), style = Kit.t.head)
        Box(Modifier.weight(1f).padding(horizontal = Space.l)) {
            now.track?.let { Words(it) } ?: Empty(Icons.Mic, stringResource(R.string.nothing), "")
        }
    }
}
