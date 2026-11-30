package gruvi.infra.media

import java.io.File
import java.util.UUID

class Bin(
    private val dir: File,
    private val cap: Long? = null,
) {
    init {
        dir.mkdirs()
        dir.listFiles { f -> f.name.endsWith(".part") }?.forEach { it.delete() }
    }

    fun file(key: String): File = File(dir, key.replace('/', '_'))

    fun has(key: String): Boolean = file(key).let { it.isFile && it.length() > 0 }

    fun hit(key: String): File? = file(key).takeIf { it.isFile && it.length() > 0 }?.also { it.setLastModified(System.currentTimeMillis()) }

    fun temp(): File = File(dir, UUID.randomUUID().toString() + ".part")

    @Synchronized
    fun put(
        key: String,
        tmp: File,
    ) {
        val f = file(key)
        if (!tmp.renameTo(f)) {
            tmp.copyTo(f, overwrite = true)
            tmp.delete()
        }
        trim()
    }

    fun drop(key: String) {
        file(key).delete()
    }

    fun size(): Long = dir.listFiles()?.sumOf { it.length() } ?: 0

    private fun trim() {
        val max = cap ?: return
        val all = dir.listFiles { f -> !f.name.endsWith(".part") }?.sortedBy { it.lastModified() } ?: return
        var total = all.sumOf { it.length() }
        for (f in all) {
            if (total <= max) break
            total -= f.length()
            f.delete()
        }
    }
}
