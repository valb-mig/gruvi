package gruvi.infra.win

import com.sun.jna.WString
import com.sun.jna.ptr.IntByReference

object Taskbar {
    fun light(): Boolean =
        runCatching {
            val v = IntByReference()
            Reg.it.RegGetValueW(Reg.user, WString(KEY), WString("SystemUsesLightTheme"), DWORD, null, v, IntByReference(4)) == 0 &&
                v.value == 1
        }.getOrDefault(false)

    private const val KEY = "Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize"
    private const val DWORD = 0x10
}
