package gruvi.lib

import gruvi.track.Album
import gruvi.track.Artist
import gruvi.track.Track
import kotlinx.coroutines.flow.Flow

interface Lib {
    suspend fun keep(t: Track)

    fun likes(): Flow<List<Track>>

    fun liked(id: Track.Id): Flow<Boolean>

    suspend fun like(t: Track, on: Boolean)

    fun lists(): Flow<List<Playlist>>

    fun list(id: Playlist.Id): Flow<List<Track>>

    fun last(): Flow<Playlist.Id?>

    suspend fun make(name: String): Playlist.Id

    suspend fun rename(id: Playlist.Id, name: String)

    suspend fun drop(id: Playlist.Id)

    suspend fun add(id: Playlist.Id, t: Track)

    suspend fun remove(id: Playlist.Id, at: Int)

    suspend fun move(id: Playlist.Id, from: Int, to: Int)

    suspend fun cover(id: Playlist.Id, image: ByteArray?)

    fun artists(): Flow<List<Artist>>

    fun follows(id: Artist.Id): Flow<Boolean>

    suspend fun follow(a: Artist, on: Boolean)

    fun albums(): Flow<List<Album>>

    fun saved(id: Album.Id): Flow<Boolean>

    suspend fun save(a: Album, on: Boolean)

    fun recent(n: Int = 50): Flow<List<Track>>

    fun searches(n: Int = 10): Flow<List<String>>
}
