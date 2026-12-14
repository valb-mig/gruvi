package gruvi.jvm.backup

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object Crate {
    const val EXT = ".gruvi"
    private const val META = "meta.json"
    private const val PREFS = "prefs.json"
    private const val DB = "gruvi.db"

    data class Read(
        val meta: Meta,
        val prefs: Map<String, String>,
        val db: File,
    )

    fun write(
        db: File,
        prefs: Map<String, String>,
        meta: Meta,
        out: OutputStream,
    ) {
        ZipOutputStream(out.buffered()).use { z ->
            z.putNextEntry(ZipEntry(META))
            z.write(meta.json().toByteArray())
            z.closeEntry()
            z.putNextEntry(ZipEntry(PREFS))
            z.write(JsonObject(prefs.mapValues { JsonPrimitive(it.value) }).toString().toByteArray())
            z.closeEntry()
            z.putNextEntry(ZipEntry(DB))
            db.inputStream().use { it.copyTo(z) }
            z.closeEntry()
        }
    }

    fun read(
        input: InputStream,
        db: File,
    ): Read {
        var meta: Meta? = null
        var prefs = emptyMap<String, String>()
        var got = false
        ZipInputStream(input.buffered()).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                when (e.name) {
                    META -> meta = Meta.of(z.readBytes().decodeToString())
                    PREFS ->
                        prefs =
                            Json
                                .parseToJsonElement(z.readBytes().decodeToString())
                                .jsonObject
                                .mapNotNull { (k, v) -> v.jsonPrimitive.contentOrNull?.let { k to it } }
                                .toMap()
                    DB -> {
                        db.outputStream().use { z.copyTo(it) }
                        got = true
                    }
                }
            }
        }
        if (!got) error("db")
        return Read(meta ?: error("meta"), prefs, db)
    }

    fun meta(input: InputStream): Meta? =
        ZipInputStream(input.buffered()).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                if (e.name == META) return@use Meta.of(z.readBytes().decodeToString())
            }
            null
        }
}
