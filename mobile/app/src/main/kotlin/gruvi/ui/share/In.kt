package gruvi.ui.share

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.media3.common.util.UnstableApi
import gruvi.app.Graph
import gruvi.app.R
import gruvi.infra.job.Jobs
import gruvi.jvm.codec.pack
import gruvi.share.Pack
import gruvi.track.Track
import gruvi.util.soft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val link = Regex("gruvi://share/[A-Za-z0-9_-]+")

fun Context.text(u: Uri): String? =
    if (u.scheme == "gruvi") {
        u.toString()
    } else {
        soft { contentResolver.openInputStream(u)?.use { it.readBytes().decodeToString() } }
    }

@UnstableApi
suspend fun Graph.open(
    ctx: Context,
    text: String?,
) {
    val p = text?.let { pack(link.find(it)?.value ?: it) }
    if (p != null) say(ctx, ctx.getString(R.string.importing))
    val ok = p != null && soft { take.keep(p) } != null
    if (ok && p is Pack.Taste) Jobs.soon(ctx)
    say(
        ctx,
        when {
            !ok -> ctx.getString(R.string.bad_file)
            p is Pack.Taste -> ctx.getString(R.string.got_taste, p.guest.name)
            else -> ctx.getString(R.string.got_list)
        },
    )
}

fun Graph.list(
    ctx: Context,
    name: String,
    tracks: List<Track>,
) {
    bg.launch {
        val ok = soft { take.keep(Pack.Songs(name, tracks)) } != null
        say(ctx, ctx.getString(if (ok) R.string.kept_list else R.string.keep_fail))
    }
}

private suspend fun say(
    ctx: Context,
    msg: String,
) = withContext(Dispatchers.Main) { Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show() }
