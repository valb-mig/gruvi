package gruvi.infra.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TrackRow::class, ArtistRow::class, AlbumRow::class, ListRow::class,
        EntryRow::class, LikeRow::class, PinRow::class, EventRow::class,
    ],
    version = 1,
)
abstract class Db : RoomDatabase() {
    abstract fun dao(): Dao

    companion object {
        fun open(ctx: Context): Db = Room.databaseBuilder(ctx, Db::class.java, "gruvi.db").build()
    }
}
