package gruvi.infra.dbus

import gruvi.infra.os.Toast
import org.freedesktop.dbus.types.UInt32
import org.freedesktop.dbus.types.Variant
import java.io.File

class Notify : Toast {
    private val notes: Notes? by lazy {
        runCatching {
            Bus.conn?.getRemoteObject(
                "org.freedesktop.Notifications",
                "/org/freedesktop/Notifications",
                Notes::class.java,
            )
        }.getOrNull()
    }
    private var id = UInt32(0)

    override fun show(
        title: String,
        body: String,
        art: File?,
    ) {
        val n = notes ?: return
        val hints =
            buildMap<String, Variant<*>> {
                art?.let { put("image-path", Variant(it.absolutePath)) }
                put("category", Variant("x-gnome.music"))
                put("transient", Variant(true))
            }
        runCatching { id = n.send("gruvi", id, art?.absolutePath ?: "audio-x-generic", title, body, emptyList(), hints, 4_000) }
    }
}
