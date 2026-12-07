package gruvi.ui.common

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream

suspend fun send(
    ctx: Context,
    name: String,
    type: String,
    write: (OutputStream) -> Unit,
) {
    val file =
        withContext(Dispatchers.IO) {
            File(ctx.cacheDir, "share").apply { mkdirs() }.resolve(name).apply { outputStream().use(write) }
        }
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.share", file)
    val out =
        Intent(Intent.ACTION_SEND)
            .setType(type)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    ctx.startActivity(Intent.createChooser(out, null))
}
