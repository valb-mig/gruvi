package gruvi.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.infra.db.Week
import gruvi.jvm.backup.Backup
import gruvi.jvm.backup.Crate
import gruvi.jvm.backup.Meta
import gruvi.ui.LocalGraph
import gruvi.ui.common.br
import gruvi.ui.kit.Action
import gruvi.ui.kit.Flip
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Line
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@UnstableApi
@Composable
fun Safe() {
    val g = LocalGraph.current
    val sheets = LocalSheets.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var last by remember { mutableStateOf(g.backup.last()) }
    var copies by remember { mutableStateOf(emptyList<Pair<File, Meta>>()) }
    var folder by remember { mutableStateOf(g.backup.folder()) }
    LaunchedEffect(Unit) { copies = withContext(Dispatchers.IO) { g.backup.copies() } }
    val ask = { input: () -> InputStream? ->
        scope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { (input() ?: error("open")).use(g.backup::stage) } }
            sheets.open { Ask(r) }
        }
    }
    val save =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(Week.MIME)) { uri: Uri? ->
            uri ?: return@rememberLauncherForActivityResult
            scope.launch {
                last = withContext(Dispatchers.IO) { ctx.contentResolver.openOutputStream(uri)?.use(g.backup::pack) } ?: last
            }
        }
    val load =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            uri?.let { ask { ctx.contentResolver.openInputStream(it) } }
        }
    val tree =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
            uri ?: return@rememberLauncherForActivityResult
            ctx.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
            folder = uri.toString()
            g.backup.folder(folder)
        }
    T(stringResource(R.string.backup_sub), style = Kit.t.sub, color = Kit.c.sub)
    Vault(last, { save.launch(g.backup.name()) }, { load.launch(arrayOf("*/*")) })
    Column(Modifier.padding(top = Space.s), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        T(stringResource(R.string.backup_copies), style = Kit.t.strong)
        T(stringResource(R.string.backup_copies_sub), style = Kit.t.sub, color = Kit.c.sub)
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.l)).background(Kit.c.raised)) {
        copies.forEach { (f, m) ->
            val title =
                m.app?.let { stringResource(R.string.backup_copy, day(m.at), it) } ?: stringResource(R.string.backup_copy_old, day(m.at))
            Line(title, stringResource(R.string.backup_copy_sub, num(m.events), num(m.likes)), { ask { f.inputStream() } })
        }
        Line(
            stringResource(R.string.backup_week),
            stringResource(if (folder != null) R.string.backup_week_on else R.string.backup_week_off),
            {
                if (folder != null) {
                    folder = null
                    g.backup.folder(null)
                } else {
                    tree.launch(null)
                }
            },
            trail = { Flip(folder != null) },
        )
        folder?.let {
            Line(stringResource(R.string.backup_folder), Uri.parse(it).lastPathSegment?.substringAfter(':'), { tree.launch(null) })
        }
    }
}

@Composable
private fun Vault(
    last: Meta?,
    export: () -> Unit,
    restore: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.l))
            .background(Kit.c.raised)
            .padding(Space.l),
        verticalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            Glyph(Icons.History, size = 16.dp, tint = Kit.c.sub)
            T(stringResource(R.string.backup_last), style = Kit.t.sub, color = Kit.c.sub)
        }
        T(
            last?.let {
                ago(it.at)
            } ?: stringResource(R.string.backup_none),
            style = Kit.t.head.copy(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold),
        )
        last?.let {
            T(stringResource(R.string.backup_counts, num(it.events), num(it.likes), num(it.lists)), style = Kit.t.sub, color = Kit.c.sub)
        }
        Row(Modifier.padding(top = Space.xs), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            Action(stringResource(R.string.backup_export), export, icon = Icons.Download, main = true)
            Action(stringResource(R.string.backup_restore), restore, icon = Icons.Upload, bg = Kit.c.line)
        }
    }
}

@UnstableApi
@Composable
private fun Ask(r: Result<Crate.Read>) {
    val g = LocalGraph.current
    val sheets = LocalSheets.current
    val scope = rememberCoroutineScope()
    val read = r.getOrNull()
    val err = r.exceptionOrNull()
    Column(Modifier.padding(horizontal = Space.xl, vertical = Space.l), verticalArrangement = Arrangement.spacedBy(Space.l)) {
        when {
            read != null -> {
                val m = read.meta
                Column {
                    T(stringResource(R.string.backup_ask), style = Kit.t.head.copy(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold))
                    T(listOfNotNull(day(m.at), m.from.ifBlank { null }, m.app).joinToString(" · "), style = Kit.t.sub, color = Kit.c.sub)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                    Num(num(m.events), stringResource(R.string.backup_events), Modifier.weight(1f))
                    Num(num(m.likes), stringResource(R.string.backup_likes), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                    Num(num(m.lists), stringResource(R.string.backup_lists), Modifier.weight(1f))
                    Num(m.last?.let(::moment) ?: "—", stringResource(R.string.backup_lastev), Modifier.weight(1f))
                }
                T(stringResource(R.string.backup_warn), style = Kit.t.sub, color = Kit.c.sub)
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    Action(stringResource(R.string.backup_restore), {
                        scope.launch(Dispatchers.IO) { g.restore(read) }
                    }, Modifier.fillMaxWidth(), main = true)
                    Action(stringResource(R.string.backup_cancel), {
                        read.db.delete()
                        sheets.close()
                    }, Modifier.fillMaxWidth())
                }
            }
            err is Backup.Newer -> {
                T(stringResource(R.string.backup_newer), style = Kit.t.head.copy(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold))
                T(stringResource(R.string.backup_newer_sub, err.meta.app ?: "?"), style = Kit.t.sub, color = Kit.c.sub)
                Action(stringResource(R.string.backup_ok), { sheets.close() }, Modifier.fillMaxWidth())
            }
            else -> {
                T(stringResource(R.string.backup_bad), style = Kit.t.body)
                Action(stringResource(R.string.backup_ok), { sheets.close() }, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun Num(
    value: String,
    label: String,
    modifier: Modifier,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(Radius.m))
            .background(Kit.c.raised)
            .padding(Space.m),
    ) {
        T(value, style = Kit.t.strong.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold))
        T(label, style = Kit.t.tiny, color = Kit.c.sub)
    }
}

@Composable
private fun ago(at: Long): String {
    val d = ChronoUnit.DAYS.between(local(at), LocalDate.now())
    return when (d) {
        0L -> stringResource(R.string.backup_today)
        1L -> stringResource(R.string.backup_yesterday)
        else -> stringResource(R.string.backup_days, d.toInt())
    }
}

@Composable
private fun day(at: Long): String =
    when (local(at)) {
        LocalDate.now() -> stringResource(R.string.backup_today)
        else -> DateTimeFormatter.ofPattern("d MMM", br).format(local(at)).trimEnd('.')
    }

private fun moment(at: Long): String =
    DateTimeFormatter.ofPattern("d MMM, HH:mm", br).format(Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault())).replace(".,", ",")

private fun local(at: Long): LocalDate = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate()

private fun num(n: Long): String = "%,d".format(br, n)
