package gruvi.infra.dbus

import gruvi.infra.os.Os
import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder

object Bus {
    const val NAME = "org.mpris.MediaPlayer2.gruvi"
    const val PATH = "/org/mpris/MediaPlayer2"

    val conn: DBusConnection? by lazy {
        if (Os.windows) null else runCatching { DBusConnectionBuilder.forSessionBus().build() }.getOrNull()
    }

    fun close() {
        runCatching { conn?.close() }
    }
}
