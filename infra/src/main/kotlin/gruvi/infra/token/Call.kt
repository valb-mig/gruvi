package gruvi.infra.token

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import com.metrolist.innertubex.extraction.PoTokenResult
import com.metrolist.innertubex.extraction.potoken.PoTokenException
import gruvi.util.soft
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

internal class Call(ctx: Context) {
    class Minted(val res: PoTokenResult, val until: Long)

    private val ctx = ctx.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val idle = Runnable { close() }
    private val back = Messenger(Handler(Looper.getMainLooper(), ::reply))
    private var link: Link? = null
    private var wait: CompletableDeferred<Bundle>? = null
    private var seq = 0

    suspend fun mint(video: String, visitor: String): Minted {
        main.removeCallbacks(idle)
        var ok = false
        try {
            val m = withTimeoutOrNull(TIMEOUT) { ask(video, visitor) } ?: throw PoTokenException("Token service timed out")
            main.postDelayed(idle, minOf(IDLE, (m.until - System.currentTimeMillis()).coerceAtLeast(0)))
            ok = true
            return m
        } finally {
            wait = null
            if (!ok) close()
        }
    }

    fun warm() {
        if (link != null) return
        connect()
        main.removeCallbacks(idle)
        main.postDelayed(idle, IDLE)
    }

    fun close() {
        main.removeCallbacks(idle)
        val old = link
        link = null
        val e = PoTokenException("Token service disconnected")
        wait?.completeExceptionally(e)
        old?.drop(e)
    }

    private suspend fun ask(video: String, visitor: String): Minted {
        val to = connect().ready.await()
        val r = CompletableDeferred<Bundle>()
        wait = r
        to.send(
            Message.obtain(null, Wire.MINT, ++seq, 0).apply {
                replyTo = back
                data =
                    Bundle().apply {
                        putString(Wire.VIDEO, video)
                        putString(Wire.VISITOR, visitor)
                    }
            },
        )
        return read(r.await())
    }

    private fun reply(m: Message): Boolean {
        if (m.what == Wire.MINT && m.arg1 == seq) wait?.complete(m.data)
        return true
    }

    private fun read(b: Bundle): Minted =
        Minted(
            PoTokenResult(
                playerRequestToken = need(b, Wire.PLAYER),
                streamingDataToken = need(b, Wire.STREAM),
                visitorData = need(b, Wire.VISITOR),
            ),
            b.getLong(Wire.UNTIL),
        )

    private fun need(b: Bundle, key: String): String =
        b.getString(key)?.takeIf { it.isNotBlank() } ?: throw PoTokenException("Token mint failed")

    private fun connect(): Link =
        link ?: Link().also {
            link = it
            it.bound = true
            val i = Intent(ctx, Den::class.java).setAction(UUID.randomUUID().toString())
            if (!ctx.bindService(i, it, Context.BIND_AUTO_CREATE)) {
                close()
                throw PoTokenException("Token service binding failed")
            }
        }

    private inner class Link :
        ServiceConnection,
        IBinder.DeathRecipient {
        val ready = CompletableDeferred<Messenger>()
        var bound = false
        private var binder: IBinder? = null

        override fun onServiceConnected(name: ComponentName, service: IBinder) {
            if (link !== this) return
            soft { service.linkToDeath(this, 0) } ?: return lost()
            binder = service
            ready.complete(Messenger(service))
        }

        override fun onServiceDisconnected(name: ComponentName) = lost()

        override fun onBindingDied(name: ComponentName) = lost()

        override fun onNullBinding(name: ComponentName) = lost()

        override fun binderDied() {
            main.post { lost() }
        }

        fun drop(e: Exception) {
            ready.completeExceptionally(e)
            binder?.let { soft { it.unlinkToDeath(this, 0) } }
            if (!bound) return
            bound = false
            soft { ctx.unbindService(this) }
        }

        private fun lost() {
            if (link === this) close()
        }
    }

    private companion object {
        const val TIMEOUT = 35_000L
        const val IDLE = 6L * 60_000L
    }
}
