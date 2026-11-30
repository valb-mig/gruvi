package gruvi.infra.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class Uids(private val dev: String) : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        listOf("playlist", "entry", "event").forEach { t ->
            db.execSQL("ALTER TABLE `$t` ADD COLUMN `uid` TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE `$t` ADD COLUMN `dev` TEXT NOT NULL DEFAULT ''")
            db.execSQL("UPDATE `$t` SET `uid` = lower(hex(randomblob(16))), `dev` = ?", arrayOf(dev))
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_${t}_uid` ON `$t` (`uid`)")
        }
    }
}
