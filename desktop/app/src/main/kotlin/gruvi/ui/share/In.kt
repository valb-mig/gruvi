package gruvi.ui.share

import gruvi.app.Graph
import gruvi.infra.os.Dirs
import gruvi.share.Pack
import gruvi.ui.Shell
import gruvi.ui.res.R
import gruvi.ui.res.intake_bad
import gruvi.ui.res.intake_list
import gruvi.ui.res.intake_taste
import gruvi.ui.res.intake_wait
import gruvi.util.soft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.net.URI

fun uri(arg: String): String? =
    when {
        arg.startsWith("gruvi:") || arg.startsWith("file:") -> arg
        File(arg).isFile -> File(arg).absoluteFile.toPath().toUri().toString()
        else -> null
    }

suspend fun receive(
    g: Graph,
    shell: Shell,
    text: String,
) {
    shell.raise()
    shell.note = getString(R.string.intake_wait)
    val p = withContext(Dispatchers.IO) { soft { g.open(read(text.trim())) } }
    shell.note =
        when (p) {
            is Pack.Songs -> getString(R.string.intake_list)
            is Pack.Taste -> getString(R.string.intake_taste, p.guest.name)
            null -> getString(R.string.intake_bad)
        }
}

private fun read(s: String): String = if (s.startsWith("file:")) File(URI(s)).readText() else s

fun pick(
    title: String,
    ext: Set<String> = setOf("gruvi"),
    from: File = Dirs.user("DOWNLOAD", "Downloads"),
): String? {
    val d =
        FileDialog(null as Frame?, title, FileDialog.LOAD).apply {
            directory = from.path
            setFilenameFilter { _, n -> n.substringAfterLast('.').lowercase() in ext }
            isVisible = true
        }
    return d.file?.let { File(d.directory, it).toPath().toUri().toString() }
}
