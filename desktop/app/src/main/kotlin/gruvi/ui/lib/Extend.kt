package gruvi.ui.lib

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import gruvi.event.Ctx.From
import gruvi.lib.Playlist
import gruvi.track.Track
import gruvi.ui.LocalGraph
import gruvi.ui.common.Oops
import gruvi.ui.common.Res
import gruvi.ui.common.load
import gruvi.ui.kit.Action
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Line
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.res.R
import gruvi.ui.res.add_all
import gruvi.ui.res.extend
import gruvi.ui.res.extend_sub
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun Extend(
    id: Playlist.Id,
    base: List<Track>,
) {
    val g = LocalGraph.current
    val sheets = LocalSheets.current
    val res by load(id) { g.chef.extend(base) }
    var added by remember { mutableStateOf(setOf<Track.Id>()) }
    Column {
        T(stringResource(R.string.extend), Modifier.padding(horizontal = Space.xl, vertical = Space.xs), style = Kit.t.head)
        T(stringResource(R.string.extend_sub), Modifier.padding(horizontal = Space.xl), style = Kit.t.sub, color = Kit.c.sub, lines = 2)
        when (val r = res) {
            Res.Wait -> Busy()
            is Res.Err -> Oops(r.e)
            is Res.Ok -> {
                Action(
                    stringResource(R.string.add_all),
                    {
                        val left = r.v.filter { it.id !in added }
                        g.bg.launch { left.forEach { g.lib.add(id, it) } }
                        sheets.close()
                    },
                    Modifier.padding(horizontal = Space.l, vertical = Space.m),
                    icon = Icons.Plus,
                    main = true,
                )
                LazyColumn {
                    items(r.v, key = { it.id.v }) { t ->
                        Line(t.title, t.by, { g.deck.play(listOf(t), 0, From.Smart) }, art = t.art, trail = {
                            if (t.id in added) {
                                Glyph(Icons.Check, size = 20.dp, tint = Kit.c.ok)
                            } else {
                                Btn(Icons.AddCircle, {
                                    g.bg.launch { g.lib.add(id, t) }
                                    added = added + t.id
                                })
                            }
                        })
                    }
                }
            }
        }
    }
}
