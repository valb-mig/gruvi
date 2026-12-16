package gruvi.db

import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@androidx.room.Dao
interface Dao {
    @Upsert
    suspend fun put(t: TrackRow)

    @Upsert
    suspend fun putAll(t: List<TrackRow>)

    @Query("SELECT * FROM track WHERE id = :id")
    suspend fun track(id: String): TrackRow?

    @Query("SELECT t.* FROM track t JOIN liked l ON l.track = t.id ORDER BY l.at DESC")
    fun likes(): Flow<List<TrackRow>>

    @Query("SELECT EXISTS(SELECT 1 FROM liked WHERE track = :id)")
    fun liked(id: String): Flow<Boolean>

    @Upsert
    suspend fun like(l: LikeRow)

    @Query("DELETE FROM liked WHERE track = :id")
    suspend fun unlike(id: String)

    @Query(
        """
        SELECT p.id, p.name, COUNT(e.id) AS n, COALESCE(SUM(t.ms), 0) AS ms,
            (SELECT t2.art FROM entry e2 JOIN track t2 ON t2.id = e2.track WHERE e2.list = p.id ORDER BY e2.pos LIMIT 1) AS art
        FROM playlist p
        LEFT JOIN entry e ON e.list = p.id
        LEFT JOIN track t ON t.id = e.track
        GROUP BY p.id
        ORDER BY p.at DESC
        """,
    )
    fun lists(): Flow<List<ListInfo>>

    @Query("SELECT t.* FROM entry e JOIN track t ON t.id = e.track WHERE e.list = :id ORDER BY e.pos")
    fun list(id: Long): Flow<List<TrackRow>>

    @Query(
        """
        SELECT list FROM entry WHERE track = (
            SELECT track FROM event WHERE kind = 'Start' AND origin = 'Playlist' ORDER BY at DESC LIMIT 1
        ) LIMIT 1
        """,
    )
    fun last(): Flow<Long?>

    @Query("SELECT * FROM entry WHERE list = :id ORDER BY pos")
    suspend fun entries(id: Long): List<EntryRow>

    @Insert
    suspend fun make(l: ListRow): Long

    @Query("UPDATE playlist SET name = :name, at = :at WHERE id = :id")
    suspend fun rename(id: Long, name: String, at: Long)

    @Query("UPDATE playlist SET at = :at WHERE id = :id")
    suspend fun touch(id: Long, at: Long)

    @Query("DELETE FROM playlist WHERE id = :id")
    suspend fun dropList(id: Long)

    @Query("DELETE FROM entry WHERE list = :id")
    suspend fun dropEntries(id: Long)

    @Insert
    suspend fun insert(e: EntryRow)

    @Query("DELETE FROM entry WHERE id = :id")
    suspend fun delete(id: Long)

    @Update
    suspend fun update(e: List<EntryRow>)

    @Transaction
    suspend fun drop(id: Long) {
        dropEntries(id)
        dropList(id)
    }

    @Transaction
    suspend fun append(id: Long, t: TrackRow, at: Long, ids: Ids) {
        put(t)
        insert(EntryRow(list = id, pos = entries(id).size, track = t.id, uid = ids.next(), dev = ids.dev))
        touch(id, at)
    }

    @Transaction
    suspend fun remove(id: Long, at: Int) {
        val all = entries(id)
        all.getOrNull(at)?.let { delete(it.id) }
        update(all.filterIndexed { i, _ -> i != at }.mapIndexed { i, e -> e.copy(pos = i) })
    }

    @Transaction
    suspend fun move(id: Long, from: Int, to: Int) {
        val all = entries(id).toMutableList()
        if (from !in all.indices || to !in all.indices) return
        all.add(to, all.removeAt(from))
        update(all.mapIndexed { i, e -> e.copy(pos = i) })
    }

    @Query("SELECT * FROM artist WHERE follow = 1 ORDER BY at DESC")
    fun follows(): Flow<List<ArtistRow>>

    @Query("SELECT EXISTS(SELECT 1 FROM artist WHERE id = :id AND follow = 1)")
    fun follows(id: String): Flow<Boolean>

    @Upsert
    suspend fun put(a: ArtistRow)

    @Query("SELECT * FROM album WHERE saved = 1 ORDER BY at DESC")
    fun saved(): Flow<List<AlbumRow>>

    @Query("SELECT EXISTS(SELECT 1 FROM album WHERE id = :id AND saved = 1)")
    fun saved(id: String): Flow<Boolean>

    @Upsert
    suspend fun put(a: AlbumRow)

    @Query(
        """
        SELECT t.* FROM track t JOIN (
            SELECT track, MAX(at) AS lt FROM event WHERE kind = 'Start' AND track IS NOT NULL GROUP BY track
        ) r ON r.track = t.id
        ORDER BY r.lt DESC LIMIT :n
        """,
    )
    fun recent(n: Int): Flow<List<TrackRow>>

    @Query(
        "SELECT query FROM event WHERE kind = 'Search' AND query IS NOT NULL GROUP BY query ORDER BY MAX(at) DESC LIMIT :n",
    )
    fun searches(n: Int): Flow<List<String>>

    @Query("SELECT * FROM pin WHERE track = :id")
    suspend fun pin(id: String): PinRow?

    @Upsert
    suspend fun put(p: PinRow)

    @Query("DELETE FROM pin WHERE track = :id")
    suspend fun unpin(id: String)

    @Insert
    suspend fun put(e: EventRow)

    @Query("SELECT * FROM save")
    fun saves(): Flow<List<SaveRow>>

    @Query("SELECT t.* FROM track t JOIN save s ON s.track = t.id WHERE s.state = 'Done' ORDER BY s.at DESC")
    fun offline(): Flow<List<TrackRow>>

    @Query("SELECT t.*, s.state FROM track t JOIN save s ON s.track = t.id WHERE s.state != 'Done' ORDER BY s.at")
    fun queue(): Flow<List<SaveInfo>>

    @Query("SELECT * FROM save WHERE state != 'Done' ORDER BY at")
    suspend fun pending(): List<SaveRow>

    @Query("SELECT state FROM save WHERE track = :id")
    suspend fun state(id: String): String?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun want(s: List<SaveRow>)

    @Query("UPDATE save SET state = 'Want' WHERE state IN ('Pause', 'Fail') AND track IN (:ids)")
    suspend fun resume(ids: List<String>)

    @Query("UPDATE save SET state = 'Pause' WHERE state = 'Want' AND track IN (:ids)")
    suspend fun pause(ids: List<String>)

    @Query("SELECT * FROM save WHERE state = 'Want' ORDER BY at LIMIT 1")
    suspend fun next(): SaveRow?

    @Query("UPDATE save SET state = 'Done', bytes = :bytes WHERE track = :id")
    suspend fun done(id: String, bytes: Long)

    @Query("UPDATE save SET state = 'Fail', bytes = 0 WHERE track = :id AND state = 'Want'")
    suspend fun fail(id: String)

    @Query("UPDATE save SET at = :at WHERE track = :id")
    suspend fun stamp(id: String, at: Long)

    @Query("DELETE FROM save WHERE track IN (:ids)")
    suspend fun unsave(ids: List<String>)

    @Transaction
    suspend fun want(tracks: List<TrackRow>, at: Long) {
        putAll(tracks)
        want(tracks.mapIndexed { i, t -> SaveRow(t.id, "Want", at + i) })
        resume(tracks.map { it.id })
    }

    @Transaction
    suspend fun move(id: String, to: Int) {
        val rows = pending()
        val from = rows.indexOfFirst { it.track == id }
        if (from < 0) return
        val order = rows.toMutableList()
        val row = order.removeAt(from)
        order.add(to.coerceIn(0, order.size), row)
        order.forEachIndexed { i, r -> if (r.at != rows[i].at) stamp(r.track, rows[i].at) }
    }
}
