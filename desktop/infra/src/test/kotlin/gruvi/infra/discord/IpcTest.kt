package gruvi.infra.discord

import gruvi.track.Artist
import gruvi.track.Track
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.net.StandardProtocolFamily
import java.net.UnixDomainSocketAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.ServerSocketChannel
import java.nio.channels.SocketChannel
import java.nio.file.Files
import kotlin.concurrent.thread

class IpcTest {
    private val track = Track(Track.Id("abc"), "Song", listOf(Artist(Artist.Id("a1"), "Band")), ms = 200_000)

    @Test
    fun talk() {
        val dir = Files.createTempDirectory("gruvi").toFile()
        val sock = dir.resolve("discord-ipc-0")
        val server = ServerSocketChannel.open(StandardProtocolFamily.UNIX).bind(UnixDomainSocketAddress.of(sock.toPath()))
        val got = mutableListOf<Pair<Int, String>>()
        val peer =
            thread {
                server.accept().use { c ->
                    got += read(c)
                    write(c, 1, """{"cmd":"DISPATCH","evt":"READY"}""")
                    got += read(c)
                    write(c, 3, "{}")
                    got += read(c)
                }
            }
        val ipc = Ipc.open("42", listOf(dir.resolve("discord-ipc-1"), sock))
        assertNotNull(ipc)
        ipc!!.send(Activity(track, 1_000, 200_000).json("Ouvir", 7))
        ipc.listen()
        ipc.close()
        peer.join()
        server.close()
        dir.deleteRecursively()

        assertEquals(listOf(0, 1, 4), got.map { it.first })
        assertEquals("42", obj(got[0].second)["client_id"]!!.jsonPrimitive.content)
        val a = obj(got[1].second)["args"]!!.jsonObject["activity"]!!.jsonObject
        assertEquals(2, a["type"]!!.jsonPrimitive.int)
        assertEquals("Song", a["details"]!!.jsonPrimitive.content)
        assertEquals(201_000, a["timestamps"]!!.jsonObject["end"]!!.jsonPrimitive.long)
        val b = a["buttons"]!!.jsonArray[0].jsonObject
        assertEquals("https://music.youtube.com/watch?v=abc", b["url"]!!.jsonPrimitive.content)
    }

    @Test
    fun absent() {
        val dir = Files.createTempDirectory("gruvi").toFile()
        assertNull(Ipc.open("42", listOf(dir.resolve("discord-ipc-0"))))
        dir.deleteRecursively()
    }

    @Test
    fun near() {
        val a = Activity(track, 10_000, 200_000)
        assertEquals(true, a.near(a.copy(start = 11_500)))
        assertEquals(false, a.near(a.copy(start = 13_000)))
        assertEquals(false, a.near(a.copy(len = 0)))
        assertEquals(false, a.near(null))
    }

    private fun obj(s: String) = Json.parseToJsonElement(s).jsonObject

    private fun read(c: SocketChannel): Pair<Int, String> {
        val h = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
        while (h.hasRemaining()) c.read(h)
        h.flip()
        val op = h.int
        val b = ByteBuffer.allocate(h.int)
        while (b.hasRemaining()) c.read(b)
        return op to String(b.array())
    }

    private fun write(
        c: SocketChannel,
        op: Int,
        s: String,
    ) {
        val body = s.toByteArray()
        val b =
            ByteBuffer
                .allocate(8 + body.size)
                .order(ByteOrder.LITTLE_ENDIAN)
                .putInt(op)
                .putInt(body.size)
                .put(body)
                .flip()
        while (b.hasRemaining()) c.write(b)
    }
}
