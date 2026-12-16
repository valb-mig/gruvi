package gruvi.db

import gruvi.jvm.codec.json
import gruvi.lib.Covers
import gruvi.lib.Lib
import gruvi.lib.Playlist
import gruvi.time.Clock
import gruvi.track.Album
import gruvi.track.Art
import gruvi.track.Artist
import gruvi.track.Track
import kotlinx.coroutines.flow.map

class Store(
    private val dao: Dao,
    private val clock: Clock,
    private val ids: Ids,
    private val covers: Covers = Covers.None,
) : Lib {
    override suspend fun keep(t: Track) = dao.put(t.row())

    override fun likes() = dao.likes().map { r -> r.map { it.track() } }

    override fun liked(id: Track.Id) = dao.liked(id.v)

    override suspend fun like(t: Track, on: Boolean) {
        if (on) {
            dao.put(t.row())
            dao.like(LikeRow(t.id.v, clock.now()))
        } else {
            dao.unlike(t.id.v)
        }
    }

    override fun lists() =
        dao.lists().map { r ->
            r.map {
                val id = Playlist.Id(it.id)
                val own = covers.of(id)
                Playlist(id, it.name, it.n, it.ms, own ?: it.art?.let(::Art), own != null)
            }
        }

    override fun list(id: Playlist.Id) = dao.list(id.v).map { r -> r.map { it.track() } }

    override fun last() = dao.last().map { v -> v?.let { Playlist.Id(it) } }

    override suspend fun make(name: String) = Playlist.Id(dao.make(ListRow(name = name, at = clock.now(), uid = ids.next(), dev = ids.dev)))

    override suspend fun rename(id: Playlist.Id, name: String) = dao.rename(id.v, name, clock.now())

    override suspend fun drop(id: Playlist.Id) {
        dao.drop(id.v)
        covers.set(id, null)
    }

    override suspend fun cover(id: Playlist.Id, image: ByteArray?) {
        covers.set(id, image)
        dao.touch(id.v, clock.now())
    }

    override suspend fun add(id: Playlist.Id, t: Track) = dao.append(id.v, t.row(), clock.now(), ids)

    override suspend fun remove(id: Playlist.Id, at: Int) = dao.remove(id.v, at)

    override suspend fun move(id: Playlist.Id, from: Int, to: Int) = dao.move(id.v, from, to)

    override fun artists() = dao.follows().map { r -> r.map { it.artist() } }

    override fun follows(id: Artist.Id) = dao.follows(id.v)

    override suspend fun follow(a: Artist, on: Boolean) {
        val id = a.id ?: return
        dao.put(ArtistRow(id.v, a.name, a.art?.url, on, clock.now()))
    }

    override fun albums() = dao.saved().map { r -> r.map { it.album() } }

    override fun saved(id: Album.Id) = dao.saved(id.v)

    override suspend fun save(a: Album, on: Boolean) {
        val id = a.id ?: return
        dao.put(AlbumRow(id.v, a.title, a.artists.json(), a.year, a.art?.url, on, clock.now()))
    }

    override fun recent(n: Int) = dao.recent(n).map { r -> r.map { it.track() } }

    override fun searches(n: Int) = dao.searches(n)
}
