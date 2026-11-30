package gruvi.infra.dbus

import org.freedesktop.dbus.DBusPath
import org.freedesktop.dbus.annotations.DBusInterfaceName
import org.freedesktop.dbus.annotations.DBusMemberName
import org.freedesktop.dbus.interfaces.DBusInterface
import org.freedesktop.dbus.messages.DBusSignal
import org.freedesktop.dbus.types.UInt32
import org.freedesktop.dbus.types.Variant

@DBusInterfaceName("org.mpris.MediaPlayer2")
interface Root : DBusInterface {
    @DBusMemberName("Raise")
    fun raise()

    @DBusMemberName("Quit")
    fun quit()
}

@DBusInterfaceName("org.mpris.MediaPlayer2.Player")
interface Player : DBusInterface {
    @DBusMemberName("Next")
    fun next()

    @DBusMemberName("Previous")
    fun previous()

    @DBusMemberName("Pause")
    fun pause()

    @DBusMemberName("PlayPause")
    fun playPause()

    @DBusMemberName("Stop")
    fun stop()

    @DBusMemberName("Play")
    fun play()

    @DBusMemberName("Seek")
    fun seek(offset: Long)

    @DBusMemberName("SetPosition")
    fun setPosition(
        track: DBusPath,
        pos: Long,
    )

    @DBusMemberName("OpenUri")
    fun openUri(uri: String)

    class Seeked(
        path: String,
        pos: Long,
    ) : DBusSignal(path, pos)
}

@DBusInterfaceName("org.freedesktop.Notifications")
interface Notes : DBusInterface {
    @DBusMemberName("Notify")
    fun send(
        app: String,
        replaces: UInt32,
        icon: String,
        summary: String,
        body: String,
        actions: List<String>,
        hints: Map<String, Variant<*>>,
        timeout: Int,
    ): UInt32
}
