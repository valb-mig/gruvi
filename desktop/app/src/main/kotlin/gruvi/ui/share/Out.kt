package gruvi.ui.share

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import gruvi.infra.os.Clip
import gruvi.infra.os.Dirs
import gruvi.jvm.codec.json
import gruvi.jvm.codec.link
import gruvi.jvm.qr.Qr
import gruvi.share.Pack
import gruvi.ui.LocalGraph
import gruvi.ui.LocalShell
import gruvi.ui.common.Res
import gruvi.ui.common.kept
import gruvi.ui.common.load
import gruvi.ui.kit.Code
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Option
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.res.R
import gruvi.ui.res.guest
import gruvi.ui.res.link_copied
import gruvi.ui.res.name_first
import gruvi.ui.res.out_file
import gruvi.ui.res.out_link
import gruvi.ui.res.out_qr
import gruvi.ui.res.qr_big
import gruvi.ui.res.qr_sub
import gruvi.util.soft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import java.io.File

private val bad = Regex("[/\\\\:*?\"<>|]")

@Composable
fun Ways(
    name: String,
    pack: suspend () -> Pack,
) {
    val g = LocalGraph.current
    val shell = LocalShell.current
    val sheets = LocalSheets.current
    Option(Icons.File, stringResource(R.string.out_file), {
        sheets.close()
        g.bg.launch { soft { write(name, pack()) }?.let { kept(shell, it) } }
    })
    Option(Icons.Qr, stringResource(R.string.out_qr), { sheets.open { Shown(name, pack) } })
    Option(Icons.Link, stringResource(R.string.out_link), {
        sheets.close()
        g.bg.launch {
            val l = soft { pack().link() } ?: return@launch
            if (Clip.put(l.toByteArray())) shell.note = getString(R.string.link_copied)
        }
    })
}

@Composable
fun mine(): () -> Unit {
    val g = LocalGraph.current
    val shell = LocalShell.current
    val sheets = LocalSheets.current
    val first = stringResource(R.string.name_first)
    return {
        val n = g.me.trim()
        if (n.isEmpty()) shell.note = first else sheets.open { Mine(n) }
    }
}

@Composable
private fun Mine(name: String) {
    val g = LocalGraph.current
    val title = stringResource(R.string.guest, name)
    Column(Modifier.padding(bottom = Space.s)) {
        T(title, Modifier.padding(horizontal = Space.xl, vertical = Space.m), style = Kit.t.head)
        Ways(title) { Pack.Taste(g.chef.portrait(name)) }
    }
}

@Composable
private fun Shown(
    name: String,
    pack: suspend () -> Pack,
) {
    val code by load(name) { withContext(Dispatchers.IO) { Qr.of(pack().link()) } }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Space.xl, vertical = Space.l),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        T(name, style = Kit.t.head)
        when (val c = code) {
            Res.Wait -> Spacer(Modifier.size(SIDE))
            is Res.Ok -> c.v?.let { Code(it, Modifier.size(SIDE)) } ?: T(stringResource(R.string.qr_big), color = Kit.c.sub)
            is Res.Err -> T(stringResource(R.string.qr_big), color = Kit.c.sub)
        }
        T(stringResource(R.string.qr_sub), style = Kit.t.sub, color = Kit.c.sub)
    }
}

private val SIDE = 340.dp

private fun write(
    name: String,
    p: Pack,
): File {
    val dir = Dirs.user("DOWNLOAD", "Downloads").resolve("gruvi").apply { mkdirs() }
    val f = dir.resolve(name.replace(bad, "_").trim().ifEmpty { "gruvi" } + ".gruvi")
    f.writeText(p.json())
    Clip.put((f.toPath().toUri().toString() + "\r\n").toByteArray(), "text/uri-list")
    return f
}
