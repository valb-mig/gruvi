package gruvi.jvm.backup

import gruvi.jvm.kv.Kv
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneId

class Backup(
    private val db: File,
    private val dir: File,
    private val kv: Kv,
    private val schema: Int,
    private val app: String,
    private val from: String,
    private val open: (File) -> Sql,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    class Newer(
        val meta: Meta,
    ) : Exception("newer")

    fun pack(out: OutputStream): Meta {
        val tmp = File(dir.apply { mkdirs() }, ".snap.db").apply { delete() }
        try {
            val m = snap(tmp, app)
            Crate.write(tmp, prefs(), m, out)
            kv.set(LAST, m.json())
            return m
        } finally {
            tmp.delete()
        }
    }

    fun last(): Meta? = kv.get(LAST)?.let { runCatching { Meta.of(it) }.getOrNull() }

    fun guard() {
        val was = kv.get(BUILD)
        if (was == app) return
        if (db.exists()) keep(AUTO, was)
        kv.set(BUILD, app)
    }

    fun keep() = keep(BEFORE, app)

    fun copies(): List<Pair<File, Meta>> =
        files()
            .mapNotNull { f -> runCatching { f.inputStream().use(Crate::meta) }.getOrNull()?.let { f to it } }
            .sortedByDescending { it.second.at }

    fun stage(input: InputStream): Crate.Read {
        val tmp = File(dir.apply { mkdirs() }, ".incoming.db").apply { delete() }
        val r = Crate.read(input, tmp)
        if (r.meta.schema > schema) {
            tmp.delete()
            throw Newer(r.meta)
        }
        return r
    }

    fun swap(r: Crate.Read) {
        SIDE.forEach { File(db.path + it).delete() }
        db.delete()
        if (!r.db.renameTo(db)) {
            r.db.copyTo(db, overwrite = true)
            r.db.delete()
        }
        r.prefs.filterKeys { it in KEYS }.forEach { (k, v) -> kv.set(k, v) }
    }

    fun folder(): String? = kv.get(FOLDER)

    fun folder(v: String?) = kv.set(FOLDER, v)

    fun due(): Boolean = folder() != null && kv.get(WEEK)?.toLongOrNull()?.let { clock() - it >= WEEK_MS } ?: true

    fun weekly(
        write: (String) -> OutputStream,
        names: () -> List<String>,
        drop: (String) -> Unit,
    ): Meta {
        val m = write(name()).use(::pack)
        kv.set(WEEK, m.at.toString())
        names().filter { it.startsWith("gruvi-") && it.endsWith(Crate.EXT) }.sorted().dropLast(WEEKS).forEach(drop)
        return m
    }

    fun name(at: Long = clock()): String = "gruvi-${day(at)}${Crate.EXT}"

    private fun keep(
        kind: String,
        version: String?,
    ) {
        dir.mkdirs()
        val tmp = File(dir, ".snap.db").apply { delete() }
        try {
            val m = snap(tmp, version)
            File(dir, "$kind-${day(m.at)}-${m.at}${Crate.EXT}").outputStream().use { Crate.write(tmp, prefs(), m, it) }
        } finally {
            tmp.delete()
        }
        copies().drop(KEEP).forEach { it.first.delete() }
    }

    private fun snap(
        tmp: File,
        version: String?,
    ): Meta =
        open(db).use { s ->
            val m =
                Meta(
                    schema = s.long("PRAGMA user_version")?.toInt() ?: schema,
                    app = version,
                    from = from,
                    dev = kv.get("dev"),
                    at = clock(),
                    events = s.long("SELECT COUNT(*) FROM event") ?: 0,
                    likes = s.long("SELECT COUNT(*) FROM liked") ?: 0,
                    lists = s.long("SELECT COUNT(*) FROM playlist") ?: 0,
                    last = s.long("SELECT MAX(at) FROM event"),
                )
            s.exec("VACUUM INTO '${tmp.absolutePath.replace("'", "''")}'")
            m
        }

    private fun files(): List<File> = dir.listFiles { f -> f.isFile && f.name.endsWith(Crate.EXT) }?.toList().orEmpty()

    private fun prefs(): Map<String, String> = KEYS.mapNotNull { k -> kv.get(k)?.let { k to it } }.toMap()

    private fun day(at: Long): String = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate().toString()

    companion object {
        const val KEEP = 3
        const val WEEKS = 4
        private const val WEEK_MS = 7L * 24 * 60 * 60 * 1000
        private const val FOLDER = "backup.dir"
        private const val WEEK = "backup.week"
        val KEYS = listOf("tier", "novelty", "level", "fade", "eq.speaker", "eq.wired", "eq.bluetooth", "guests")
        private const val LAST = "backup.last"
        private const val BUILD = "backup.build"
        private const val AUTO = "auto"
        private const val BEFORE = "antes"
        private val SIDE = listOf("-wal", "-shm", "-journal")
    }
}
