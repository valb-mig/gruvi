package gruvi.infra.yt

import gruvi.infra.kv.Kv
import gruvi.infra.net.Http
import gruvi.source.Broke
import gruvi.source.Tier
import gruvi.track.Track
import kotlinx.coroutines.runBlocking
import okhttp3.Request
import org.junit.Assume
import org.junit.Before
import org.junit.Test

class LiveTest {
    private val ok = Http.ok()
    private val tube = Tube(Http.ktor(ok), Kv.Mem())

    @Before
    fun gate() = Assume.assumeTrue(System.getProperty("live") == "1")

    @Test
    fun catalog() =
        runBlocking {
            tube.warm()
            val songs = tube.music.songs("deftones change in the house of flies")
            songs.take(3).forEach { println("song ${it.id.v} ${it.kind} ${it.title} | ${it.by} | ${it.album?.title} | ${it.ms}") }
            val who = songs.first().artists.first { it.id != null }
            val page = tube.music.artist(who.id!!)
            println(
                "artist ${page.artist.name} top=${page.top.size} albums=${page.albums.size} singles=${page.singles.size}",
            )
            println("related ${page.related.take(6).joinToString { it.name }}")
            val disc = tube.music.album(page.albums.first().id!!)
            val by = disc.album.artists.joinToString { it.name }
            println("album ${disc.album.title} ${disc.album.year} by $by tracks=${disc.tracks.size}")
            disc.tracks.take(2).forEach { println("  ${it.title} ${it.ms} ${it.kind}") }
            val radio = tube.music.radio(songs.first().id)
            println("radio ${radio.size}: ${radio.take(5).joinToString { "${it.title} (${it.kind})" }}")
            println("hints ${tube.music.hints("linkin p").take(4)}")
            val clip = tube.music.track(Track.Id("kXYiU_JCYtU"))
            println("clip ${clip?.title} ${clip?.kind} ${clip?.by}")
            val alts = tube.music.alts(clip!!)
            alts.forEach { println("  alt ${it.id.v} ${it.kind} ${it.title} | ${it.by} | ${it.ms}") }
        }

    @Test
    fun streams() =
        runBlocking {
            tube.warm()
            listOf("hzRltUL5M3k", "kXYiU_JCYtU").forEach { id ->
                listOf(Tier.Max, Tier.Eco).forEach { tier ->
                    val t0 = System.currentTimeMillis()
                    try {
                        val s = tube.audio.open(Track.Id(id), tier)
                        val dt = System.currentTimeMillis() - t0
                        val req =
                            Request
                                .Builder()
                                .url(s.url)
                                .header("Range", "bytes=0-65535")
                                .apply { s.headers.forEach { (k, v) -> header(k, v) } }
                                .build()
                        val code = ok.newCall(req).execute().use { it.code }
                        println(
                            "stream $id $tier -> ${s.fmt} hls=${s.hls} chunk=${s.chunk} len=${s.len} in ${dt}ms http=$code",
                        )
                    } catch (e: Broke) {
                        println("stream $id $tier FAILED ${e.fault} ${e.cause}")
                    }
                }
            }
        }
}
