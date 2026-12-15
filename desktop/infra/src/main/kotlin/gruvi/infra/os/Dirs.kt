package gruvi.infra.os

import java.awt.Desktop
import java.io.File
import java.util.concurrent.TimeUnit

object Dirs {
    private val home = File(System.getProperty("user.home"))

    private fun at(
        env: String,
        fallback: String,
    ): File = File(System.getenv(env)?.takeIf { it.isNotBlank() } ?: home.resolve(fallback).path, "gruvi").apply { mkdirs() }

    val config: File by lazy { if (Os.windows) at("APPDATA", "AppData/Roaming") else at("XDG_CONFIG_HOME", ".config") }
    val data: File by lazy { if (Os.windows) config else at("XDG_DATA_HOME", ".local/share") }
    val cache: File by lazy { if (Os.windows) at("LOCALAPPDATA", "AppData/Local") else at("XDG_CACHE_HOME", ".cache") }
    val run: File by lazy { if (Os.windows) cache else at("XDG_RUNTIME_DIR", ".cache") }

    fun sub(
        root: File,
        name: String,
    ): File = root.resolve(name).apply { mkdirs() }

    fun open(dir: File) {
        runCatching { if (Os.windows) Desktop.getDesktop().open(dir) else ProcessBuilder("xdg-open", dir.path).start() }
    }

    fun user(
        kind: String,
        fallback: String,
    ): File {
        val dir =
            if (Os.windows) {
                null
            } else {
                runCatching {
                    val p = ProcessBuilder("xdg-user-dir", kind).start()
                    p.waitFor(2, TimeUnit.SECONDS)
                    p.inputStream
                        .bufferedReader()
                        .readText()
                        .trim()
                }.getOrNull()
            }
        return dir?.takeIf { it.isNotBlank() }?.let(::File) ?: home.resolve(fallback)
    }
}
