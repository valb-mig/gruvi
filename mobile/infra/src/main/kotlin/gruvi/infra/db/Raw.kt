package gruvi.infra.db

import android.database.sqlite.SQLiteDatabase
import gruvi.jvm.backup.Sql
import java.io.File

class Raw(
    file: File,
) : Sql {
    private val d = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.ENABLE_WRITE_AHEAD_LOGGING)

    override fun exec(q: String) = d.execSQL(q)

    override fun long(q: String): Long? = d.rawQuery(q, null).use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null }

    override fun close() = d.close()
}
