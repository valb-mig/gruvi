package gruvi.infra.win

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.WString

object Scheme {
    fun bind(exe: String) {
        runCatching {
            val api = Native.load("advapi32", Reg::class.java)
            put(api, "", null, "URL:gruvi")
            put(api, "", "URL Protocol", "")
            put(api, "\\DefaultIcon", null, "\"$exe\",0")
            put(api, "\\shell\\open\\command", null, "\"$exe\" \"%1\"")
        }
    }

    fun unbind() {
        runCatching { Native.load("advapi32", Reg::class.java).RegDeleteTreeW(user, WString(ROOT)) }
    }

    private fun put(
        api: Reg,
        path: String,
        name: String?,
        value: String,
    ) = api.RegSetKeyValueW(user, WString(ROOT + path), name?.let(::WString), SZ, WString(value), (value.length + 1) * 2)

    @Suppress("FunctionName")
    internal interface Reg : Library {
        fun RegSetKeyValueW(
            key: Pointer,
            sub: WString,
            name: WString?,
            type: Int,
            data: WString,
            size: Int,
        ): Int

        fun RegDeleteTreeW(
            key: Pointer,
            sub: WString,
        ): Int
    }

    private const val ROOT = "Software\\Classes\\gruvi"
    private const val SZ = 1
    private val user = Pointer(-0x7fffffffL)
}
