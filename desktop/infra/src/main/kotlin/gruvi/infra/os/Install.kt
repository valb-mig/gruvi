package gruvi.infra.os

import java.awt.Desktop
import java.io.File
import java.net.URI
import java.util.concurrent.TimeUnit

object Install {
    private val home = File(System.getProperty("user.home"), ".local/opt/gruvi")

    fun asset(): String? =
        when {
            Os.windows -> "gruvi-setup.exe".takeIf { exe().startsWith(programs()) }
            exe().startsWith(home.path) -> "gruvi-desktop.tar.gz"
            else -> null
        }

    fun run(file: File): Boolean =
        runCatching {
            if (Os.windows) {
                ProcessBuilder(file.path).start()
                false
            } else {
                swap(file)
            }
        }.getOrDefault(false)

    fun page(url: String) {
        runCatching { if (Os.windows) Desktop.getDesktop().browse(URI(url)) else ProcessBuilder("xdg-open", url).start() }
    }

    private fun exe(): String = System.getProperty("jpackage.app-path") ?: ProcessHandle.current().info().command().orElse("")

    private fun programs(): String = File(System.getenv("LOCALAPPDATA").orEmpty(), "Programs\\gruvi").path

    private fun swap(file: File): Boolean {
        val root = home.parentFile
        val fresh = File(root, "gruvi.new").apply { deleteRecursively() }
        fresh.mkdirs()
        val untar = ProcessBuilder("tar", "-xzf", file.path, "-C", fresh.path).start()
        if (!untar.waitFor(2, TimeUnit.MINUTES) || untar.exitValue() != 0) return false
        val unpacked = File(fresh, "gruvi").takeIf { File(it, "bin/gruvi").exists() } ?: return false
        val old = File(root, "gruvi.old").apply { deleteRecursively() }
        if (!home.renameTo(old)) return false
        if (!unpacked.renameTo(home)) {
            old.renameTo(home)
            return false
        }
        old.deleteRecursively()
        fresh.deleteRecursively()
        return true
    }
}
