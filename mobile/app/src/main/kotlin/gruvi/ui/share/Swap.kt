package gruvi.ui.share

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.infra.job.Jobs
import gruvi.share.Pack
import gruvi.ui.LocalGraph
import gruvi.ui.kit.Action
import gruvi.ui.kit.Field
import gruvi.ui.kit.Ghost
import gruvi.ui.kit.Header
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Line
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Option
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val NAME = "share.name"

@UnstableApi
@Composable
fun Swap() {
    val g = LocalGraph.current
    val ctx = LocalContext.current
    val sheets = LocalSheets.current
    val guests by g.book.all().collectAsState()
    val pick =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
            if (u != null) g.bg.launch { g.open(ctx.applicationContext, ctx.text(u)) }
        }
    Column {
        Header(stringResource(R.string.swap), stringResource(R.string.swap_sub), Icons.Share)
        Row(Modifier.padding(horizontal = Space.l), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            Action(stringResource(R.string.my_taste), { sheets.open { Mine() } }, icon = Icons.Share)
            Action(stringResource(R.string.import_file), { pick.launch(arrayOf("*/*")) }, icon = Icons.Import)
        }
        guests.forEach { guest ->
            Line(
                stringResource(R.string.guest, guest.name),
                stringResource(R.string.guest_sub, guest.artists.size),
                {},
                art = guest.artists.firstOrNull()?.first?.art,
                circle = true,
                trail = {
                    Ghost(Icons.Close, {
                        g.bg.launch {
                            g.book.drop(guest.name)
                            Jobs.soon(ctx)
                        }
                    })
                },
            )
        }
    }
}

@UnstableApi
@Composable
private fun Mine() {
    val g = LocalGraph.current
    val ctx = LocalContext.current
    val sheets = LocalSheets.current
    var name by remember { mutableStateOf(g.kv.get(NAME).orEmpty()) }
    val pack: suspend () -> Pack = { Pack.Taste(g.chef.portrait(name.trim())) }
    val go = { then: () -> Unit ->
        val n = name.trim()
        if (n.isNotEmpty()) {
            g.kv.set(NAME, n)
            then()
        }
    }
    Column(Modifier.padding(bottom = Space.l), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        Column(Modifier.padding(horizontal = Space.xl, vertical = Space.m)) {
            T(stringResource(R.string.my_taste), style = Kit.t.head)
            T(stringResource(R.string.my_taste_sub), style = Kit.t.sub, color = Kit.c.sub, lines = 3)
        }
        Field(
            name,
            { name = it },
            stringResource(R.string.your_name),
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.l),
            icon = false,
        )
        Option(Icons.Share, stringResource(R.string.send_file), {
            go {
                val file = ctx.getString(R.string.guest, name.trim())
                g.bg.launch {
                    val p = pack()
                    withContext(Dispatchers.Main) { p.send(ctx, file) }
                }
                sheets.close()
            }
        })
        Option(Icons.Qr, stringResource(R.string.show_qr), { go { sheets.open { Scan(pack) } } })
    }
}
