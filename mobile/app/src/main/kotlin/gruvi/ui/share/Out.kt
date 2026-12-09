package gruvi.ui.share

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import gruvi.app.R
import gruvi.jvm.codec.json
import gruvi.jvm.codec.link
import gruvi.jvm.qr.Qr
import gruvi.share.Pack
import gruvi.ui.common.Res
import gruvi.ui.common.load
import gruvi.ui.common.send
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Code
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val odd = Regex("[^\\p{L}\\p{N} ._-]")

suspend fun Pack.send(
    ctx: Context,
    name: String,
) {
    val file = name.replace(odd, "").trim().ifEmpty { "gruvi" }
    val bytes = withContext(Dispatchers.Default) { json().toByteArray() }
    send(ctx, "$file.gruvi", "application/octet-stream") { it.write(bytes) }
}

@Composable
fun Scan(make: suspend () -> Pack) {
    val res by load { withContext(Dispatchers.Default) { Qr.of(make().link()) } }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.xl, vertical = Space.m),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        T(stringResource(R.string.show_qr), Modifier.fillMaxWidth(), style = Kit.t.head)
        val qr = (res as? Res.Ok)?.v
        when {
            res == Res.Wait -> Busy()
            qr != null -> {
                Code(qr, Modifier.fillMaxWidth())
                T(stringResource(R.string.qr_scan), style = Kit.t.sub, color = Kit.c.sub)
            }
            else -> T(stringResource(R.string.qr_big), Modifier.fillMaxWidth(), style = Kit.t.sub, color = Kit.c.sub, lines = 2)
        }
    }
}
