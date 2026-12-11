package gruvi.infra.mpv

import com.sun.jna.Pointer
import com.sun.jna.ptr.DoubleByReference

class Mpv(
    opts: Map<String, String>,
) {
    sealed interface Event {
        data class Flag(
            val name: String,
            val on: Boolean,
        ) : Event

        data class Num(
            val name: String,
            val v: Double?,
        ) : Event

        data class Ended(
            val reason: Reason,
            val error: String?,
        ) : Event

        data object Started : Event

        data object Loaded : Event

        data object Restart : Event
    }

    enum class Reason { Eof, Stop, Quit, Error, Redirect, Other }

    private val lib = Lib.it
    private val ctx: Pointer =
        run {
            C.it.setlocale(NUMERIC, "C")
            lib.mpv_create() ?: error("mpv")
        }
    private var loop: Thread? = null

    @Volatile private var alive = true

    init {
        opts.forEach { (k, v) -> lib.mpv_set_option_string(ctx, k, v) }
        check(lib.mpv_initialize(ctx) >= 0) { "mpv init" }
    }

    fun observe(
        flags: List<String>,
        nums: List<String>,
    ) {
        flags.forEach { lib.mpv_observe_property(ctx, 0, it, FLAG) }
        nums.forEach { lib.mpv_observe_property(ctx, 0, it, DOUBLE) }
    }

    fun start(on: (Event) -> Unit) {
        loop =
            Thread({
                while (alive) {
                    val e = Ev(lib.mpv_wait_event(ctx, -1.0))
                    when (e.id) {
                        SHUTDOWN -> return@Thread
                        START -> on(Event.Started)
                        LOADED -> on(Event.Loaded)
                        RESTART -> on(Event.Restart)
                        END -> e.data?.let { on(end(End(it))) }
                        CHANGE -> e.data?.let { prop(Prop(it))?.let(on) }
                    }
                }
            }, "mpv").apply {
                isDaemon = true
                start()
            }
    }

    private fun end(e: End): Event.Ended {
        val r =
            when (e.reason) {
                0 -> Reason.Eof
                2 -> Reason.Stop
                3 -> Reason.Quit
                4 -> Reason.Error
                5 -> Reason.Redirect
                else -> Reason.Other
            }
        return Event.Ended(r, if (r == Reason.Error) lib.mpv_error_string(e.error) else null)
    }

    private fun prop(p: Prop): Event? {
        val n = p.name ?: return null
        val d = p.data
        return when (p.format) {
            FLAG -> Event.Flag(n, d?.getInt(0) == 1)
            DOUBLE -> Event.Num(n, d?.getDouble(0))
            NONE -> Event.Num(n, null)
            else -> null
        }
    }

    fun cmd(vararg args: String): Int = lib.mpv_command(ctx, arrayOf(*args, null))

    fun async(vararg args: String): Int = lib.mpv_command_async(ctx, 0, arrayOf(*args, null))

    fun set(
        name: String,
        v: String,
    ): Int = lib.mpv_set_property_string(ctx, name, v)

    fun num(name: String): Double? {
        val r = DoubleByReference()
        return if (lib.mpv_get_property(ctx, name, DOUBLE, r) >= 0) r.value else null
    }

    fun text(name: String): String? =
        lib.mpv_get_property_string(ctx, name)?.let { p ->
            p.getString(0).also { lib.mpv_free(p) }
        }

    fun close() {
        alive = false
        lib.mpv_wakeup(ctx)
        loop?.join(1_000)
        lib.mpv_terminate_destroy(ctx)
    }

    private companion object {
        const val NUMERIC = 1
        const val NONE = 0
        const val FLAG = 3
        const val DOUBLE = 5
        const val SHUTDOWN = 1
        const val START = 6
        const val END = 7
        const val LOADED = 8
        const val RESTART = 21
        const val CHANGE = 22
    }
}
