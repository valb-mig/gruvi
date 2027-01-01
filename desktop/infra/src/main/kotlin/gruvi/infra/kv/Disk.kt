package gruvi.infra.kv

import gruvi.jvm.kv.Kv
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.util.Properties
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class Disk(
    private val file: File,
) : Kv {
    private val p = Properties().apply { if (file.exists()) file.inputStream().use(::load) }
    private val io = Executors.newSingleThreadScheduledExecutor { r -> Thread(r, "kv").apply { isDaemon = true } }
    private val dirty = AtomicBoolean(false)

    override fun get(k: String): String? = p.getProperty(k)

    override fun set(
        k: String,
        v: String?,
    ) {
        if (v == null) p.remove(k) else p.setProperty(k, v)
        if (dirty.compareAndSet(false, true)) io.schedule(::save, 500, TimeUnit.MILLISECONDS)
    }

    fun save() {
        if (!dirty.getAndSet(false)) return
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.outputStream().use { p.store(it, null) }
        Files.move(tmp.toPath(), file.toPath(), REPLACE_EXISTING)
    }
}
