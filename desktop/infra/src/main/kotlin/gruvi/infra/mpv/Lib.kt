package gruvi.infra.mpv

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer
import com.sun.jna.Structure
import com.sun.jna.ptr.DoubleByReference
import gruvi.infra.os.Os

@Suppress("FunctionName")
internal interface Lib : Library {
    fun mpv_create(): Pointer?

    fun mpv_initialize(ctx: Pointer): Int

    fun mpv_terminate_destroy(ctx: Pointer)

    fun mpv_set_option_string(
        ctx: Pointer,
        name: String,
        data: String,
    ): Int

    fun mpv_command(
        ctx: Pointer,
        args: Array<String?>,
    ): Int

    fun mpv_command_async(
        ctx: Pointer,
        reply: Long,
        args: Array<String?>,
    ): Int

    fun mpv_set_property_string(
        ctx: Pointer,
        name: String,
        data: String,
    ): Int

    fun mpv_get_property(
        ctx: Pointer,
        name: String,
        format: Int,
        data: DoubleByReference,
    ): Int

    fun mpv_get_property_string(
        ctx: Pointer,
        name: String,
    ): Pointer?

    fun mpv_free(data: Pointer)

    fun mpv_observe_property(
        ctx: Pointer,
        reply: Long,
        name: String,
        format: Int,
    ): Int

    fun mpv_wait_event(
        ctx: Pointer,
        timeout: Double,
    ): Pointer

    fun mpv_wakeup(ctx: Pointer)

    fun mpv_error_string(error: Int): String

    companion object {
        val it: Lib by lazy {
            System.getProperty("compose.application.resources.dir")?.let { NativeLibrary.addSearchPath(name, it) }
            Native.load(name, Lib::class.java, if (Os.windows) emptyMap() else mapOf(Library.OPTION_OPEN_FLAGS to LAZY))
        }

        private val name = if (Os.windows) "libmpv-2" else "mpv"
        private const val LAZY = 1
    }
}

internal interface C : Library {
    fun setlocale(
        category: Int,
        locale: String,
    ): String?

    companion object {
        val it: C by lazy { Native.load(if (Os.windows) "ucrtbase" else "c", C::class.java) }
    }
}

@Structure.FieldOrder("id", "error", "reply", "data")
internal class Ev(
    p: Pointer,
) : Structure(p) {
    @JvmField var id: Int = 0

    @JvmField var error: Int = 0

    @JvmField var reply: Long = 0

    @JvmField var data: Pointer? = null

    init {
        read()
    }
}

@Structure.FieldOrder("name", "format", "data")
internal class Prop(
    p: Pointer,
) : Structure(p) {
    @JvmField var name: String? = null

    @JvmField var format: Int = 0

    @JvmField var data: Pointer? = null

    init {
        read()
    }
}

@Structure.FieldOrder("reason", "error", "entry")
internal class End(
    p: Pointer,
) : Structure(p) {
    @JvmField var reason: Int = 0

    @JvmField var error: Int = 0

    @JvmField var entry: Long = 0

    init {
        read()
    }
}
