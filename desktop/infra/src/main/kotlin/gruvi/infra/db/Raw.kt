package gruvi.infra.db

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import gruvi.jvm.backup.Sql
import java.io.File

class Raw(
    file: File,
) : Sql {
    private val c = BundledSQLiteDriver().open(file.absolutePath)

    override fun exec(q: String) = c.execSQL(q)

    override fun long(q: String): Long? = c.prepare(q).use { s -> if (s.step() && !s.isNull(0)) s.getLong(0) else null }

    override fun close() = c.close()
}
