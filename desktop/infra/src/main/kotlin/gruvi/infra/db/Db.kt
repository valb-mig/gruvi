package gruvi.infra.db

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import gruvi.db.AlbumRow
import gruvi.db.ArtistRow
import gruvi.db.Dao
import gruvi.db.EdgeRow
import gruvi.db.EntryRow
import gruvi.db.EventRow
import gruvi.db.GenreRow
import gruvi.db.HintRow
import gruvi.db.LikeRow
import gruvi.db.ListRow
import gruvi.db.Mind
import gruvi.db.MixRow
import gruvi.db.PinRow
import gruvi.db.ReleaseRow
import gruvi.db.SaveRow
import gruvi.db.SeenRow
import gruvi.db.TagRow
import gruvi.db.TaggedRow
import gruvi.db.TrackRow
import kotlinx.coroutines.Dispatchers
import java.io.File

@Database(
    entities = [
        TrackRow::class, ArtistRow::class, AlbumRow::class, ListRow::class,
        EntryRow::class, LikeRow::class, PinRow::class, EventRow::class,
        EdgeRow::class, SeenRow::class, MixRow::class, HintRow::class, ReleaseRow::class, SaveRow::class,
        TagRow::class, TaggedRow::class, GenreRow::class,
    ],
    version = Db.VERSION,
)
abstract class Db : RoomDatabase() {
    abstract fun dao(): Dao

    abstract fun mind(): Mind

    companion object {
        const val VERSION = 5

        fun open(file: File): Db =
            Room
                .databaseBuilder<Db>(file.absolutePath)
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)
                .build()
    }
}
