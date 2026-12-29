package gruvi.infra.win

import com.sun.jna.Callback
import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer

internal fun interface Proc : Callback {
    fun call(
        hwnd: Pointer,
        msg: Int,
        w: Long,
        l: Long,
    ): Long
}

internal fun interface Each : Callback {
    fun call(
        hwnd: Pointer,
        l: Long,
    ): Boolean
}

@Suppress("FunctionName")
internal interface User : Library {
    fun SetWindowLongPtrW(
        hwnd: Pointer,
        index: Int,
        proc: Proc,
    ): Pointer?

    fun CallWindowProcW(
        proc: Pointer,
        hwnd: Pointer,
        msg: Int,
        w: Long,
        l: Long,
    ): Long

    fun EnumChildWindows(
        hwnd: Pointer,
        each: Each,
        l: Long,
    ): Boolean

    fun SetWindowPos(
        hwnd: Pointer,
        after: Pointer?,
        x: Int,
        y: Int,
        w: Int,
        h: Int,
        flags: Int,
    ): Boolean

    fun ScreenToClient(
        hwnd: Pointer,
        point: IntArray,
    ): Boolean

    fun GetClientRect(
        hwnd: Pointer,
        rect: IntArray,
    ): Boolean

    fun GetDpiForWindow(hwnd: Pointer): Int

    fun GetSystemMetricsForDpi(
        index: Int,
        dpi: Int,
    ): Int

    fun IsZoomed(hwnd: Pointer): Boolean

    fun ShowWindow(
        hwnd: Pointer,
        how: Int,
    ): Boolean

    fun PostMessageW(
        hwnd: Pointer,
        msg: Int,
        w: Long,
        l: Long,
    ): Boolean

    fun TrackMouseEvent(track: Pointer): Boolean

    companion object {
        val it: User by lazy { Native.load("user32", User::class.java) }
    }
}
