package gruvi.infra.win

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.ptr.IntByReference
import java.awt.Window

object Caption {
    fun paint(window: Window) {
        runCatching {
            val hwnd = Native.getWindowPointer(window)
            set(hwnd, DARK, 1)
            set(hwnd, BORDER, 0x252727)
            set(hwnd, FILL, 0x000000)
            set(hwnd, TEXT, 0x888D8F)
            set(hwnd, CORNER, ROUND)
        }
    }

    private fun set(
        hwnd: Pointer,
        attr: Int,
        value: Int,
    ) = Dwm.it.DwmSetWindowAttribute(hwnd, attr, IntByReference(value), 4)

    @Suppress("FunctionName")
    internal interface Dwm : Library {
        fun DwmSetWindowAttribute(
            hwnd: Pointer,
            attr: Int,
            value: IntByReference,
            size: Int,
        ): Int

        companion object {
            val it: Dwm by lazy { Native.load("dwmapi", Dwm::class.java) }
        }
    }

    private const val DARK = 20
    private const val BORDER = 34
    private const val FILL = 35
    private const val TEXT = 36
    private const val CORNER = 33
    private const val ROUND = 2
}
