package gruvi.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gruvi.infra.os.Install
import gruvi.jvm.update.Updater
import gruvi.ui.LocalGraph
import gruvi.ui.common.br
import gruvi.ui.common.bytes
import gruvi.ui.kit.Action
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.res.R
import gruvi.ui.res.update_cancel
import gruvi.ui.res.update_fail
import gruvi.ui.res.update_from
import gruvi.ui.res.update_go
import gruvi.ui.res.update_name
import gruvi.ui.res.update_new
import gruvi.ui.res.update_on
import gruvi.ui.res.update_open
import gruvi.ui.res.update_page
import gruvi.ui.res.update_pull
import gruvi.ui.res.update_retry
import gruvi.ui.res.update_today
import gruvi.ui.res.update_yesterday
import org.jetbrains.compose.resources.stringResource
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Composable
fun Update() {
    val g = LocalGraph.current
    val s by g.updater.state.collectAsState()
    val r = s.release ?: return
    val v = g.updater.version(r) ?: return
    Column(
        Modifier
            .padding(top = 58.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.l))
            .background(Kit.c.raised)
            .padding(Space.l),
        verticalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            Glyph(Icons.Download, size = 16.dp, tint = Kit.c.sub)
            T(stringResource(R.string.update_new), style = Kit.t.sub, color = Kit.c.sub)
        }
        T(stringResource(R.string.update_name, v.toString()), style = Kit.t.head.copy(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold))
        when (s) {
            is Updater.State.Pull -> {
                val p = s as Updater.State.Pull
                val pct = if (p.size > 0) (p.done * 100 / p.size).toInt() else 0
                T(stringResource(R.string.update_pull, bytes(p.done), bytes(p.size), "$pct%"), style = Kit.t.sub, color = Kit.c.sub)
                Bar(pct / 100f)
            }
            is Updater.State.Ready -> T(stringResource(R.string.update_open), style = Kit.t.sub, color = Kit.c.sub)
            is Updater.State.Fail -> T(stringResource(R.string.update_fail), style = Kit.t.sub, color = Kit.c.sub)
            else -> {
                val from = stringResource(R.string.update_from, g.updater.now.toString())
                val line = listOfNotNull(released(r.at), g.updater.size(r)?.let(::bytes), from).joinToString(" · ")
                T(line, style = Kit.t.sub, color = Kit.c.sub)
            }
        }
        Row(Modifier.padding(top = Space.xs), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            when {
                s is Updater.State.Pull -> Action(stringResource(R.string.update_cancel), { g.updater.stop() }, bg = Kit.c.line)
                s is Updater.State.Ready -> {}
                !g.updater.direct -> Action(stringResource(R.string.update_page), { Install.page(r.page) }, icon = Icons.Link, main = true)
                s is Updater.State.Fail -> Action(stringResource(R.string.update_retry), {
                    g.updater.pull()
                }, icon = Icons.Download, main = true)
                else -> Action(stringResource(R.string.update_go), { g.updater.pull() }, icon = Icons.Download, main = true)
            }
        }
    }
}

@Composable
private fun Bar(p: Float) {
    Box(
        Modifier
            .padding(vertical = Space.xs)
            .fillMaxWidth()
            .height(3.dp)
            .clip(RoundedCornerShape(50))
            .background(Kit.c.line),
    ) {
        Box(Modifier.fillMaxWidth(p.coerceIn(0f, 1f)).fillMaxHeight().background(Kit.c.text))
    }
}

@Composable
private fun released(at: Long): String? {
    if (at <= 0) return null
    val day = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate()
    return when (ChronoUnit.DAYS.between(day, LocalDate.now())) {
        0L -> stringResource(R.string.update_today)
        1L -> stringResource(R.string.update_yesterday)
        else -> stringResource(R.string.update_on, DateTimeFormatter.ofPattern("d MMM", br).format(day).trimEnd('.'))
    }
}
