package gruvi.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.lib.Saves
import gruvi.track.Track
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Option
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.ring
import gruvi.ui.kit.tap
import kotlinx.coroutines.launch

@UnstableApi
@Composable
fun Save(list: List<Track>) {
    val g = LocalGraph.current
    val sheets = LocalSheets.current
    val states by remember { g.saves.states() }.collectAsState(emptyMap())
    val done = list.count { states[it.id] == Saves.State.Done }
    val left = list.filter { states[it.id] == Saves.State.Want || states[it.id] == Saves.State.Pause }
    when {
        left.isNotEmpty() -> Going(list, done, left, left.none { states[it.id] == Saves.State.Want })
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

@UnstableApi
@Composable
private fun Going(
    list: List<Track>,
    done: Int,
    left: List<Track>,
    held: Boolean,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val run = remember { g.saves.run() }.collectAsState(null)
    val ids = remember(list) { list.map { it.id }.toSet() }
    val idle by remember { derivedStateOf { run.value == null } }
    val wait = !held && idle && remember(idle) { g.waits() }
    val quiet = held || wait
    val ink = if (quiet) Kit.c.sub else Kit.c.text
    val arc = if (quiet) Kit.c.faint else Kit.c.text
    val base = Kit.c.line
    Row(
        Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(50))
            .background(Kit.c.raised)
            .tap { nav.go(Key.Saved) }
            .padding(start = Space.m, end = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Box(Modifier.size(20.dp).ring({ part(run, ids, done, list.size) }, arc, base), contentAlignment = Alignment.Center) {
            Glyph(
                when {
                    held -> Icons.Pause
                    wait -> Icons.Wifi
                    else -> Icons.Arrow
                },
                size = 11.dp,
                tint = ink,
            )
        }
        if (wait) {
            T(stringResource(R.string.save_wifi), style = Kit.t.strong, color = ink)
        } else {
            T(stringResource(if (held) R.string.save_held else R.string.save_on), style = Kit.t.strong, color = ink)
            T(stringResource(R.string.save_of, done, list.size), style = Kit.t.strong, color = Kit.c.sub)
        }
        Box(Modifier.padding(start = Space.xs).width(1.dp).height(18.dp).background(base))
        Btn(Icons.Close, { g.bg.launch { g.saves.drop(left) } }, size = 32.dp, glyph = 16.dp, tint = Kit.c.sub)
    }
}

private fun part(
    run: State<Saves.Run?>,
    ids: Set<Track.Id>,
    done: Int,
    n: Int,
): Float {
    val f = run.value?.takeIf { it.id in ids }?.part ?: 0f
    return (done + f) / n
}
