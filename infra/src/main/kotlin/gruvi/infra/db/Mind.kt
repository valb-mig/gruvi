package gruvi.infra.db

import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@androidx.room.Dao
interface Mind {
    @Query("SELECT * FROM event WHERE at >= :since ORDER BY at")
    suspend fun events(since: Long): List<EventRow>

    @Query("SELECT * FROM track WHERE id IN (:ids)")
    suspend fun tracks(ids: List<String>): List<TrackRow>

    @Query("SELECT DISTINCT t.* FROM entry e JOIN track t ON t.id = e.track")
    suspend fun kept(): List<TrackRow>

    @Query("SELECT * FROM edge")
    suspend fun edges(): List<EdgeRow>

    @Query("SELECT * FROM edge WHERE b IN (:ids)")
    suspend fun named(ids: List<String>): List<EdgeRow>

    @Query("SELECT at FROM seen WHERE artist = :a")
    suspend fun seen(a: String): Long?

    @Query("DELETE FROM edge WHERE a = :a")
    suspend fun cut(a: String)

    @Upsert
    suspend fun link(e: List<EdgeRow>)

    @Upsert
    suspend fun mark(s: SeenRow)

    @Transaction
    suspend fun relate(a: String, rows: List<EdgeRow>, at: Long) {
        cut(a)
        link(rows)
        mark(SeenRow(a, at))
    }

    @Query("SELECT * FROM mix ORDER BY pos")
    fun mixes(): Flow<List<MixRow>>

    @Query("SELECT * FROM hint ORDER BY pos")
    fun hints(): Flow<List<HintRow>>

    @Query("SELECT MAX(made) FROM mix")
    suspend fun made(): Long?

    @Query("DELETE FROM mix")
    suspend fun wipeMixes()

    @Query("DELETE FROM hint")
    suspend fun wipeHints()

    @Insert
    suspend fun putMixes(m: List<MixRow>)

    @Insert
    suspend fun putHints(h: List<HintRow>)

    @Query("SELECT id FROM `release` WHERE id IN (:ids)")
    suspend fun released(ids: List<String>): List<String>

    @Upsert
    suspend fun release(r: List<ReleaseRow>)

    @Transaction
    suspend fun swap(h: List<HintRow>) {
        wipeHints()
        putHints(h)
    }

    @Transaction
    suspend fun save(m: List<MixRow>, h: List<HintRow>) {
        wipeMixes()
        putMixes(m)
        swap(h)
    }
}
