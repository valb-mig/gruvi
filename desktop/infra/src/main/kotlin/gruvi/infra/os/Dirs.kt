package gruvi.infra.os

import java.io.File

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
}
