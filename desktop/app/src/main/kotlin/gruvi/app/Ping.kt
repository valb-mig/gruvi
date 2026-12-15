package gruvi.app

import gruvi.infra.dbus.Notify
import gruvi.jvm.yt.Thumb
import gruvi.track.Track
import gruvi.ui.Shell
import gruvi.util.soft
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import okhttp3.Request
import java.io.File

class Ping(
    private val g: Graph,
    private val shell: Shell,
    private val scope: CoroutineScope,
) {
    private val toast = Notify()

    fun start() {
        scope.launch {
            g.deck.now
                .filter { it.playing }
                .mapNotNull { it.track }
                .distinctUntilChanged { a, b -> a.id == b.id }
                .collect { t ->
                    if (shell.shown && shell.focused) return@collect
                    toast.show(t.title, t.by, soft { cover(t) })
                }
        }
    }

    private fun cover(t: Track): File? {
        val a = t.art ?: return null
        val f = File(g.art, t.id.v + ".jpg")
        if (f.length() > 0) return f
        g.ok.newCall(Request.Builder().url(Thumb.at(a.url, 256)).build()).execute().use { r ->
            if (!r.isSuccessful) return null
            f.outputStream().use { r.body.byteStream().copyTo(it) }
        }
        return f
    }
}
