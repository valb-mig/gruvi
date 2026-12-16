package gruvi.db

import androidx.room.ColumnInfo
import androidx.room.Embedded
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

@Entity(tableName = "playlist", indices = [Index("uid", unique = true)])
data class ListRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val at: Long,
    @ColumnInfo(defaultValue = "") val uid: String,
    @ColumnInfo(defaultValue = "") val dev: String,
)

@Entity(tableName = "entry", indices = [Index("list", "pos"), Index("track"), Index("uid", unique = true)])
data class EntryRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val list: Long,
    val pos: Int,
    val track: String,
    @ColumnInfo(defaultValue = "") val uid: String,
    @ColumnInfo(defaultValue = "") val dev: String,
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

@Entity(tableName = "event", indices = [Index("kind", "at"), Index("track"), Index("session"), Index("uid", unique = true)])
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
    @ColumnInfo(defaultValue = "NULL") val artist: String? = null,
    @ColumnInfo(defaultValue = "") val uid: String,
    @ColumnInfo(defaultValue = "") val dev: String,
)

data class ListInfo(
    val id: Long,
    val name: String,
    val n: Int,
    val ms: Long,
    val art: String?,
)

@Entity(tableName = "edge", primaryKeys = ["a", "b"], indices = [Index("b")])
data class EdgeRow(
    val a: String,
    val b: String,
    val w: Double,
    val name: String,
    val art: String?,
)

@Entity(tableName = "seen")
data class SeenRow(
    @PrimaryKey val artist: String,
    val at: Long,
)

@Entity(tableName = "mix")
data class MixRow(
    @PrimaryKey val id: String,
    val kind: String,
    val seeds: String,
    val items: String,
    val made: Long,
    val pos: Int,
    @ColumnInfo(defaultValue = "NULL") val ref: String? = null,
    @ColumnInfo(defaultValue = "NULL") val name: String? = null,
)

@Entity(tableName = "hint")
data class HintRow(
    @PrimaryKey val artist: String,
    val name: String,
    val art: String?,
    val because: String,
    val score: Double,
    val pos: Int,
)

@Entity(tableName = "release")
data class ReleaseRow(
    @PrimaryKey val id: String,
    val at: Long,
)

@Entity(tableName = "save", indices = [Index("state")])
data class SaveRow(
    @PrimaryKey val track: String,
    val state: String,
    val at: Long,
    val bytes: Long = 0,
)

data class SaveInfo(
    @Embedded val track: TrackRow,
    val state: String,
)

@Entity(tableName = "tag", primaryKeys = ["artist", "name"])
data class TagRow(
    val artist: String,
    val name: String,
    val w: Double,
)

@Entity(tableName = "tagged")
data class TaggedRow(
    @PrimaryKey val artist: String,
    val at: Long,
)

@Entity(tableName = "genre")
data class GenreRow(
    @PrimaryKey val name: String,
    val gate: String,
    val near: String?,
    val score: Double,
    val pos: Int,
)
