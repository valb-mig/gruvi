package gruvi.infra.win

import com.sun.jna.WString

object Scheme {
    fun bind(exe: String) {
        runCatching {
            put("", null, "URL:gruvi")
            put("", "URL Protocol", "")
            put("\\DefaultIcon", null, "\"$exe\",0")
            put("\\shell\\open\\command", null, "\"$exe\" \"%1\"")
        }
    }

    private fun put(
        path: String,
        name: String?,
        value: String,
    ) = Reg.it.RegSetKeyValueW(Reg.user, WString(ROOT + path), name?.let(::WString), SZ, WString(value), (value.length + 1) * 2)

    private const val ROOT = "Software\\Classes\\gruvi"
    private const val SZ = 1
}
