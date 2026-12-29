package gruvi.infra.win

import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import java.awt.Window

class Frame(
    private val zone: Zone,
) {
    private val before = HashMap<Pointer, Pointer>()
    private val outer = Proc(::frame)
    private val inner = Proc(::child)
    private var root: Pointer? = null
    private var pressed = Part.Body

    fun hook(window: Window) {
        if (root != null) return
        runCatching {
            val hwnd = Native.getWindowPointer(window)
            root = hwnd
            swap(hwnd, outer)
            children(hwnd)
            refresh(hwnd)
            refresh(hwnd)
        }
    }

    private fun swap(
        hwnd: Pointer,
        proc: Proc,
    ) {
        if (hwnd in before) return
        User.it.SetWindowLongPtrW(hwnd, PROC, proc)?.let { before[hwnd] = it }
    }

    private fun children(hwnd: Pointer) {
        User.it.EnumChildWindows(
            hwnd,
            { c, _ ->
                swap(c, inner)
                true
            },
            0,
        )
    }

    private fun refresh(hwnd: Pointer) = User.it.SetWindowPos(hwnd, null, 0, 0, 0, 0, CHANGED)

    private fun pass(
        hwnd: Pointer,
        msg: Int,
        w: Long,
        l: Long,
    ): Long = before[hwnd]?.let { User.it.CallWindowProcW(it, hwnd, msg, w, l) } ?: 0

    private fun child(
        hwnd: Pointer,
        msg: Int,
        w: Long,
        l: Long,
    ): Long {
        val top = root
        if (msg == HIT && top != null && hit(top, l) != BODY) return THROUGH
        return pass(hwnd, msg, w, l)
    }

    private fun frame(
        hwnd: Pointer,
        msg: Int,
        w: Long,
        l: Long,
    ): Long {
        when (msg) {
            SIZE_FRAME -> if (w != 0L) return measure(hwnd, w, l)
            HIT -> {
                val usual = pass(hwnd, msg, w, l)
                return if (usual == BODY) hit(hwnd, l) else usual
            }
            SIZE -> {
                val was = zone.zoomed.value
                zone.zoom(w == ZOOMED)
                if (was != zone.zoomed.value) User.it.PostMessageW(hwnd, AGAIN, 0, 0)
            }
            AGAIN -> {
                refresh(hwnd)
                return 0
            }
            BORN -> children(hwnd)
            OVER -> {
                val p = Part.of(w.toInt())
                zone.hover(if (p.button) p else Part.Body)
                watch(hwnd)
                if (p.button) return 0
            }
            LEFT -> zone.hover(Part.Body)
            DOWN, TWICE -> {
                pressed = Part.of(w.toInt())
                if (pressed.button) return 0
            }
            UP -> {
                val p = Part.of(w.toInt())
                val same = p == pressed
                pressed = Part.Body
                if (p.button) {
                    if (same) act(hwnd, p)
                    return 0
                }
            }
        }
        return pass(hwnd, msg, w, l)
    }

    private fun act(
        hwnd: Pointer,
        p: Part,
    ) {
        zone.hover(Part.Body)
        when (p) {
            Part.Min -> User.it.ShowWindow(hwnd, MINIMIZE)
            Part.Max -> User.it.ShowWindow(hwnd, if (User.it.IsZoomed(hwnd)) RESTORE else MAXIMIZE)
            Part.Close -> User.it.PostMessageW(hwnd, CLOSE, 0, 0)
            else -> {}
        }
    }

    private fun measure(
        hwnd: Pointer,
        w: Long,
        l: Long,
    ): Long {
        val rect = Pointer(l)
        val top = rect.getInt(TOP)
        val r = pass(hwnd, SIZE_FRAME, w, l)
        rect.setInt(TOP, if (User.it.IsZoomed(hwnd)) top + edge(hwnd) else top)
        return r
    }

    private fun hit(
        hwnd: Pointer,
        l: Long,
    ): Long {
        val at = intArrayOf(l.toShort().toInt(), (l shr 16).toShort().toInt())
        val size = IntArray(4)
        User.it.ScreenToClient(hwnd, at)
        User.it.GetClientRect(hwnd, size)
        val p = zone.at(at[0].toFloat(), at[1].toFloat(), size[2].toFloat())
        val border = at[1] in 0 until edge(hwnd) / 2 && at[0] in 0 until size[2] && !User.it.IsZoomed(hwnd)
        return if (border) UPPER else p.code.toLong()
    }

    private fun edge(hwnd: Pointer): Int {
        val dpi = User.it.GetDpiForWindow(hwnd)
        return User.it.GetSystemMetricsForDpi(THICK, dpi) + User.it.GetSystemMetricsForDpi(PADDED, dpi)
    }

    private fun watch(hwnd: Pointer) {
        val m = Memory(24)
        m.setInt(0, 24)
        m.setInt(4, LEAVING)
        m.setPointer(8, hwnd)
        m.setInt(16, 0)
        User.it.TrackMouseEvent(m)
    }

    private companion object {
        const val PROC = -4
        const val TOP = 4L
        const val CHANGED = 0x37
        const val SIZE = 0x0005
        const val CLOSE = 0x0010
        const val SIZE_FRAME = 0x0083
        const val HIT = 0x0084
        const val OVER = 0x00A0
        const val DOWN = 0x00A1
        const val UP = 0x00A2
        const val TWICE = 0x00A3
        const val BORN = 0x0210
        const val LEFT = 0x02A2
        const val AGAIN = 0x8000 + 0x67
        const val LEAVING = 0x12
        const val THICK = 33
        const val PADDED = 92
        const val MAXIMIZE = 3
        const val MINIMIZE = 6
        const val RESTORE = 9
        const val ZOOMED = 2L
        const val BODY = 1L
        const val UPPER = 12L
        const val THROUGH = -1L
    }
}
