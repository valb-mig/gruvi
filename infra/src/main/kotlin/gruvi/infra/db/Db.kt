package gruvi.infra.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TrackRow::class, ArtistRow::class, AlbumRow::class, ListRow::class,
        EntryRow::class, LikeRow::class, PinRow::class, EventRow::class,
        EdgeRow::class, SeenRow::class, MixRow::class, HintRow::class, ReleaseRow::class, SaveRow::class,
        TagRow::class, TaggedRow::class, GenreRow::class,
    ],
    version = 5,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4)],
)
abstract class Db : RoomDatabase() {
    abstract fun dao(): Dao

    abstract fun mind(): Mind

    companion object {
        fun open(ctx: Context, dev: String): Db = Room.databaseBuilder(ctx, Db::class.java, "gruvi.db").addMigrations(Uids(dev)).build()
    }
}
