package gruvi.infra.os

import java.io.File
import java.util.concurrent.TimeUnit

object Dirs {
    private val home = File(System.getProperty("user.home"))

    private fun xdg(
        env: String,
        fallback: String,
    ): File = File(System.getenv(env)?.takeIf { it.isNotBlank() } ?: home.resolve(fallback).path, "gruvi").apply { mkdirs() }

    val config: File by lazy { xdg("XDG_CONFIG_HOME", ".config") }
    val data: File by lazy { xdg("XDG_DATA_HOME", ".local/share") }
    val cache: File by lazy { xdg("XDG_CACHE_HOME", ".cache") }

    fun sub(
        root: File,
        name: String,
    ): File = root.resolve(name).apply { mkdirs() }

    fun open(dir: File) {
        runCatching { ProcessBuilder("xdg-open", dir.path).start() }
    }

    fun user(
        kind: String,
        fallback: String,
    ): File {
        val dir =
            runCatching {
                val p = ProcessBuilder("xdg-user-dir", kind).start()
                p.waitFor(2, TimeUnit.SECONDS)
                p.inputStream
                    .bufferedReader()
                    .readText()
                    .trim()
            }.getOrNull()
        return dir?.takeIf { it.isNotBlank() }?.let(::File) ?: home.resolve(fallback)
    }
}
