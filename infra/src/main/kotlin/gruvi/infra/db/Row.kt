package gruvi.infra.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "track")
data class TrackRow(
    @PrimaryKey val id: String,
    val title: String,
    val artists: String,
    val albumId: String?,
    val albumTitle: String?,
    val ms: Long?,
    val art: String?,
    val kind: String,
    val explicit: Boolean,
)

@Entity(tableName = "artist")
data class ArtistRow(
    @PrimaryKey val id: String,
    val name: String,
    val art: String?,
    val follow: Boolean,
    val at: Long,
)

@Entity(tableName = "album")
data class AlbumRow(
    @PrimaryKey val id: String,
    val title: String,
    val artists: String,
    val year: Int?,
    val art: String?,
    val saved: Boolean,
    val at: Long,
)

@Entity(tableName = "playlist")
data class ListRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val at: Long,
)

@Entity(tableName = "entry", indices = [Index("list", "pos"), Index("track")])
data class EntryRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val list: Long,
    val pos: Int,
    val track: String,
)

@Entity(tableName = "liked")
data class LikeRow(
    @PrimaryKey val track: String,
    val at: Long,
)

@Entity(tableName = "pin")
data class PinRow(
    @PrimaryKey val track: String,
    val src: String,
    val by: String,
)

@Entity(tableName = "event", indices = [Index("kind", "at"), Index("track"), Index("session")])
data class EventRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val at: Long,
    val off: Int,
    val session: Long,
    val out: String,
    val origin: String,
    val track: String?,
    val ms: Long,
    val query: String?,
)

data class ListInfo(
    val id: Long,
    val name: String,
    val n: Int,
    val ms: Long,
    val art: String?,
)
