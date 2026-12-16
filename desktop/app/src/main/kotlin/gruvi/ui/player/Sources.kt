package gruvi.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import gruvi.source.Level
import gruvi.source.Pin
import gruvi.track.Track
import gruvi.ui.LocalGraph
import gruvi.ui.common.Oops
import gruvi.ui.common.Res
import gruvi.ui.common.decibels
import gruvi.ui.common.label
import gruvi.ui.common.load
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Head
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Line
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.clock
import gruvi.ui.kit.glass
import gruvi.ui.res.R
import gruvi.ui.res.source_auto
import gruvi.ui.res.source_auto_sub
import gruvi.ui.res.source_sub
import gruvi.ui.res.source_title
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

@Composable
fun Sources(t: Track) {
    val g = LocalGraph.current
    val sheets = LocalSheets.current
    val live by g.line.playing.collectAsState()
    val loud by g.line.loud.collectAsState()
    val even by g.settings.level.collectAsState()
    val res by load(t.id) { g.resolve.options(t) to g.resolve.pinned(t) }
    val pick = { src: Track? ->
        g.bg.launch {
            g.resolve.pin(t, src)
            if (src != null) g.tracker.pin(t)
            withContext(Dispatchers.Main) { g.deck.reload() }
        }
        sheets.close()
    }
    Column {
        Head(t.art, stringResource(R.string.source_title), stringResource(R.string.source_sub))
        when (val r = res) {
            Res.Wait -> Busy()
            is Res.Err -> Oops(r.e)
            is Res.Ok -> {
                val (opts, pin) = r.v
                val user = pin?.takeIf { it.by == Pin.By.User }
                LazyColumn {
                    item {
                        Line(
                            stringResource(R.string.source_auto),
                            stringResource(R.string.source_auto_sub),
                            { pick(null) },
                            lead = {
                                Box(Modifier.size(48.dp).clip(CircleShape).background(glass), contentAlignment = Alignment.Center) {
                                    Glyph(Icons.Wave, size = 22.dp, tint = Kit.c.text)
                                }
                            },
                            trail = { if (user == null) Glyph(Icons.Check, size = 20.dp, tint = Kit.c.text) },
                        )
                    }
                    items(opts, key = { it.id.v }) { o ->
                        Line(
                            o.title,
                            listOfNotNull(
                                label(o.kind),
                                o.by.ifBlank { null },
                                o.ms?.let(::clock),
                                loud?.takeIf { even && live?.src?.id == o.id }?.let { decibels(Level.gain(it)) },
                            ).joinToString(" · "),
                            { pick(o) },
                            art = o.art,
                            active = live?.src?.id == o.id,
                            trail = { if (user?.src?.id == o.id) Glyph(Icons.Check, size = 20.dp, tint = Kit.c.text) },
                        )
                    }
                }
            }
        }
    }
}
