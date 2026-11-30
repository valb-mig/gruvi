package gruvi.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import gruvi.lib.Saves
import gruvi.track.Track
import gruvi.ui.LocalGraph
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Chip
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Option
import gruvi.ui.res.R
import gruvi.ui.res.downloading
import gruvi.ui.res.undownload
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun Save(list: List<Track>) {
    val g = LocalGraph.current
    val sheets = LocalSheets.current
    val states by remember { g.saves.states() }.collectAsState(emptyMap())
    val done = list.count { states[it.id] == Saves.State.Done }
    val busy = list.any { states[it.id] == Saves.State.Want }
    when {
        busy -> Chip(stringResource(R.string.downloading, done, list.size), icon = Icons.Download, tone = Kit.c.info)
        list.isNotEmpty() && done == list.size ->
            Btn(Icons.Saved, {
                sheets.open {
                    Option(Icons.Trash, stringResource(R.string.undownload), {
                        g.bg.launch { g.saves.drop(list) }
                        sheets.close()
                    }, tone = Kit.c.bad)
                }
            }, bg = Kit.c.raised, tint = Kit.c.ok)
        else -> Btn(Icons.Download, { g.bg.launch { g.saves.want(list) } }, bg = Kit.c.raised)
    }
}
