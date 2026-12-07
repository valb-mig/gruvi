package gruvi.jvm.codec

import gruvi.jvm.kv.Book
import gruvi.jvm.kv.Kv
import gruvi.jvm.qr.Qr
import gruvi.share.Guest
import gruvi.share.Pack
import gruvi.track.Album
import gruvi.track.Art
import gruvi.track.Artist
import gruvi.track.Track
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PackTest {
    private val rnd = Random(7)
    private val abc = ('a'..'z') + ('A'..'Z') + ('0'..'9') + '-' + '_'

    private fun id(n: Int) = (1..n).map { abc[rnd.nextInt(abc.size)] }.joinToString("")

    private fun artist() = Artist(Artist.Id("UC" + id(22)), "Artista " + id(6), Art("https://lh3.googleusercontent.com/" + id(40)))

    private fun track() =
        Track(
            Track.Id(id(11)),
            "Faixa " + id(8),
            listOf(artist()),
            Album(Album.Id("MPREb_" + id(11)), "Disco"),
            200_000,
            Art("https://i.ytimg.com/" + id(30)),
        )

    private fun guest() = Guest("Ana", List(30) { artist() to rnd.nextDouble() }, List(25) { track() }, 1_765_000_000_000)

    @Test
    fun file() {
        val p = Pack.Songs("Estrada", List(5) { track() })
        assertEquals(p, pack(p.json()))
        val t = Pack.Taste(guest())
        val back = pack(t.json()) as Pack.Taste
        assertEquals(t.guest.songs, back.guest.songs)
        assertEquals(t.guest.artists.map { it.first }, back.guest.artists.map { it.first })
    }

    @Test
    fun link() {
        val p = Pack.Songs("Estrada", List(100) { track() })
        val l = p.link()
        val back = pack(l) as Pack.Songs
        assertEquals(p.tracks.map { it.id }, back.tracks.map { it.id })
        assertTrue(back.tracks.all { it.title.isEmpty() })
        assertNotNull(Qr.of(l))
        val t = Pack.Taste(guest()).link()
        assertEquals("Ana", (pack(t) as Pack.Taste).guest.name)
        assertNotNull(Qr.of(t))
        println("songs ${l.length} taste ${t.length} qr ${Qr.of(l)!!.size}/${Qr.of(t)!!.size}")
    }

    @Test
    fun junk() {
        assertNull(pack("gruvi://share/!!!"))
        assertNull(pack("{\"k\":\"songs\",\"n\":\"x\",\"t\":[]}"))
        assertNull(pack("nada"))
        assertNull(Qr.of("x".repeat(5000)))
    }

    @Test
    fun book() =
        runBlocking {
            val kv = Kv.Mem()
            Book(kv).apply {
                put(guest())
                put(guest().copy(name = "Bia"))
                put(guest().copy(name = "Ana", songs = emptyList()))
                drop("Bia")
            }
            val all = Book(kv).all().value
            assertEquals(listOf("Ana"), all.map { it.name })
            assertTrue(all.single().songs.isEmpty())
        }
}
