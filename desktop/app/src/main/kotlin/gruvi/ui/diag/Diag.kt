package gruvi.ui.diag

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import gruvi.ui.LocalGraph
import gruvi.ui.common.Top
import gruvi.ui.common.count
import gruvi.ui.common.label
import gruvi.ui.common.tone
import gruvi.ui.kit.Dot
import gruvi.ui.kit.Header
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.res.R
import gruvi.ui.res.diag
import gruvi.ui.res.diag_client
import gruvi.ui.res.diag_expires
import gruvi.ui.res.diag_format
import gruvi.ui.res.diag_idle
import gruvi.ui.res.diag_log
import gruvi.ui.res.diag_now
import gruvi.ui.res.diag_source
import gruvi.ui.res.diag_tier
import gruvi.ui.res.diag_track
import gruvi.ui.res.events
import org.jetbrains.compose.resources.stringResource
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun Diag() {
    val g = LocalGraph.current
    val log by g.health.log.collectAsState()
    val live by g.line.playing.collectAsState()
    val tier by g.settings.tier.collectAsState()
    val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.ROOT) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
        item { Top(stringResource(R.string.diag)) }
        item { Header(stringResource(R.string.diag_now), icon = Icons.Wave) }
        val l = live
        if (l == null) {
            item { Fact(stringResource(R.string.diag_idle), "") }
        } else {
            item { Fact(stringResource(R.string.diag_track), l.track.title) }
            item { Fact(stringResource(R.string.diag_source), "${label(l.src.kind)} · ${l.src.id.v}") }
            item { Fact(stringResource(R.string.diag_client), l.stream.fmt.client) }
            item {
                Fact(
                    stringResource(R.string.diag_format),
                    "itag ${l.stream.fmt.itag} · ${label(l.stream.fmt.codec)} · ${l.stream.fmt.kbps} kbps",
                )
            }
            item { Fact(stringResource(R.string.diag_expires), l.stream.until?.let { fmt.format(Date(it)) } ?: "-") }
        }
        item { Fact(stringResource(R.string.diag_tier), "${tier.name} → ${tier.on(g.net.metered()).name}") }
        item { Header(stringResource(R.string.diag_log), count(R.plurals.events, log.size), Icons.Pulse) }
        items(log.asReversed()) { e ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space.l, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s),
            ) {
                T(fmt.format(Date(e.at)), Modifier.width(64.dp), style = Kit.t.tiny, color = Kit.c.faint)
                Dot(tone(e.state), 6)
                T(label(e.state), Modifier.weight(1f), style = Kit.t.sub, lines = 2)
                T(e.id?.v.orEmpty(), style = Kit.t.tiny, color = Kit.c.faint)
            }
        }
    }
}

@Composable
private fun Fact(
    k: String,
    v: String,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.l, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        T(k, Modifier.width(96.dp), style = Kit.t.sub, color = Kit.c.sub)
        T(v, Modifier.weight(1f), style = Kit.t.sub, lines = 2)
    }
}
