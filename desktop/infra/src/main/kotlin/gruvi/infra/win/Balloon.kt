package gruvi.infra.win

import gruvi.infra.os.Toast
import java.awt.EventQueue
import java.awt.Image
import java.awt.SystemTray
import java.awt.TrayIcon
import java.io.File
import javax.swing.Timer

class Balloon(
    private val icon: () -> Image,
) : Toast {
    private var tray: TrayIcon? = null
    private val drop = Timer(6_000) { remove() }.apply { isRepeats = false }

    override fun show(
        title: String,
        body: String,
        art: File?,
    ) {
        EventQueue.invokeLater {
            val t = tray ?: add() ?: return@invokeLater
            t.displayMessage(title, body, TrayIcon.MessageType.NONE)
            drop.restart()
        }
    }

    private fun add(): TrayIcon? =
        runCatching {
            TrayIcon(icon(), "gruvi").apply {
                isImageAutoSize = true
                SystemTray.getSystemTray().add(this)
            }
        }.getOrNull()?.also { tray = it }

    private fun remove() {
        tray?.let { runCatching { SystemTray.getSystemTray().remove(it) } }
        tray = null
    }
}
