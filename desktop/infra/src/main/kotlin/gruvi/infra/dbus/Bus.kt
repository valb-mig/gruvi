package gruvi.infra.dbus

import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder

object Bus {
    const val NAME = "org.mpris.MediaPlayer2.gruvi"
    const val PATH = "/org/mpris/MediaPlayer2"

    val conn: DBusConnection? by lazy { runCatching { DBusConnectionBuilder.forSessionBus().build() }.getOrNull() }

    fun claim(): Boolean {
        val c = conn ?: return true
        return runCatching {
            c.requestBusName(NAME)
            true
        }.getOrDefault(false)
    }

    fun raise() {
        runCatching { conn?.getRemoteObject(NAME, PATH, Root::class.java)?.raise() }
    }

    fun open(uri: String) {
        runCatching { conn?.getRemoteObject(NAME, PATH, Player::class.java)?.openUri(uri) }
    }

    fun close() {
        runCatching { conn?.close() }
    }
}
