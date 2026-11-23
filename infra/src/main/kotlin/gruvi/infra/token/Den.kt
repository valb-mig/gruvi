package gruvi.infra.token

import android.app.Service
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.Process
import android.webkit.WebView
import gruvi.util.soft
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

class Den : Service() {
    private val bonds = mutableMapOf<String, Bond>()

    override fun onCreate() {
        super.onCreate()
        if (!dir) {
            dir = true
            WebView.setDataDirectorySuffix(DIR)
        }
        live++
    }

    override fun onBind(intent: Intent): IBinder = Bond().also { bonds[requireNotNull(intent.action)] = it }.messenger.binder

    override fun onUnbind(intent: Intent): Boolean {
        bonds.remove(intent.action)?.close()
        return false
    }

    override fun onDestroy() {
        bonds.values.forEach(Bond::close)
        bonds.clear()
        super.onDestroy()
        live--
        Handler(Looper.getMainLooper()).post { if (live == 0) Process.killProcess(Process.myPid()) }
    }

    private inner class Bond {
        private val scope = MainScope()
        private var warm: WebView? = soft { WebView(applicationContext) }
        private var mint: Mint? = null
        private var owner: String? = null
        private var player: String? = null
        private var busy = false
        val messenger = Messenger(Handler(Looper.getMainLooper(), ::take))

        fun close() {
            warm?.destroy()
            warm = null
            scope.cancel()
            reset()
        }

        private fun take(m: Message): Boolean {
            if (m.what != Wire.MINT) return false
            val to = m.replyTo ?: return true
            val id = m.arg1
            val visitor = m.data.getString(Wire.VISITOR) ?: return true
            val video = m.data.getString(Wire.VIDEO) ?: return true
            if (busy) return true
            busy = true
            scope.launch {
                val out = answer(visitor, video)
                soft { to.send(Message.obtain(null, Wire.MINT, id, 0).apply { data = out }) }
            }
            return true
        }

        private suspend fun answer(visitor: String, video: String): Bundle =
            try {
                serve(visitor, video)
            } catch (e: CancellationException) {
                if (!scope.isActive) throw e
                reset()
                Bundle()
            } catch (_: Exception) {
                reset()
                Bundle()
            } finally {
                busy = false
            }

        private suspend fun serve(visitor: String, video: String): Bundle {
            val m = ready(visitor, video)
            val p = player ?: m.make(visitor).also { player = it }
            val s = m.make(video)
            return Bundle().apply {
                putString(Wire.PLAYER, p)
                putString(Wire.STREAM, s)
                putString(Wire.VISITOR, visitor)
                putLong(Wire.UNTIL, m.until)
            }
        }

        private suspend fun ready(visitor: String, video: String): Mint {
            mint?.takeIf { !it.dead && !it.stale && owner == visitor }?.let { return it }
            reset()
            owner = visitor
            val w = warm
            warm = null
            return Mint.open(this@Den, visitor, video, w).also { mint = it }
        }

        private fun reset() {
            mint?.close()
            mint = null
            player = null
            owner = null
        }
    }

    private companion object {
        const val DIR = "token"
        var dir = false
        var live = 0
    }
}

internal object Wire {
    const val MINT = 1
    const val VIDEO = "video"
    const val VISITOR = "visitor"
    const val PLAYER = "player"
    const val STREAM = "stream"
    const val UNTIL = "until"
}
