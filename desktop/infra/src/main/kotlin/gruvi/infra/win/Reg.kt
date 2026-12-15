package gruvi.infra.win

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.WString
import com.sun.jna.ptr.IntByReference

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

    fun RegGetValueW(
        key: Pointer,
        sub: WString,
        name: WString,
        flags: Int,
        type: IntByReference?,
        data: IntByReference,
        size: IntByReference,
    ): Int

    companion object {
        val it: Reg by lazy { Native.load("advapi32", Reg::class.java) }
        val user = Pointer(-0x7fffffffL)
    }
}
