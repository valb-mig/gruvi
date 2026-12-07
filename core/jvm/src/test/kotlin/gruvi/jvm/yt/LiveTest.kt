package gruvi.jvm.yt

import gruvi.catalog.within
import gruvi.event.Ctx
import gruvi.event.Event
import gruvi.jvm.kv.Kv
import gruvi.jvm.kv.Shows
import gruvi.jvm.net.Http
import gruvi.show.Reel
import gruvi.show.Scout
import gruvi.show.Show
import gruvi.show.Tunes
import gruvi.source.Broke
import gruvi.source.Tier
import gruvi.taste.History
import gruvi.taste.Profile
import gruvi.time.Clock
import gruvi.track.Artist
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
    fun shows() =
        runBlocking {
            tube.warm()
            val vids = tube.music.videos("limp bizkit pinkpop 2001")
            vids.take(4).forEach { println("video ${it.id.v} ${it.kind} ${it.title} | ${it.by} | ${it.ms} show=${Show.of(it)}") }
            val scout = Scout(tube.music, Shows(Kv.Mem()))
            listOf("cyRIdVoDYG4", "kucLcpuwcY4", "c0-hvjV2A5Y").forEach { id ->
                val t = tube.music.track(Track.Id(id))!!
                val c = scout.of(t)
                println(
                    "show $id ${t.title} show=${Show.of(t)} -> ${c?.artists?.joinToString {
                        "${it.name}(${it.id?.v})"
                    }} cues=${c?.cues?.map { it.title }}",
                )
            }
        }

    @Test
    fun within() =
        runBlocking {
            tube.warm()
            listOf("UCPuIr0zPwjWcTO4WSEK6hGg" to "diniboy", "UCXe06VQdj4l_LyuUGh__DQg" to "rollin").forEach { (id, q) ->
                val a = tube.music.artist(Artist.Id(id)).artist
                val found = tube.music.within(a, q)
                println("within ${a.name} '$q' -> ${found.size}: ${found.take(4).joinToString { "${it.title} (${it.kind})" }}")
            }
        }

    @Test
    fun reel() =
        runBlocking<Unit> {
            tube.warm()
            val now = System.currentTimeMillis()
            val ctx = Ctx(1, Ctx.Out.Other, Ctx.From.Search)
            val concert = tube.music.track(Track.Id("cyRIdVoDYG4"))!!
            val song = tube.music.songs("deftones change in the house of flies").first()
            val plays = listOf(concert, song, song).map { Event(Event.Kind.Full, now, 0, ctx, it) }
            val history =
                object : History {
                    override suspend fun events(since: Long) = plays

                    override suspend fun kept() = emptyList<Track>()
                }
            val p = Profile.of(Tunes(history).events(0), emptyList(), now)
            println("reel music top ${p.top(3).mapNotNull { p.who[it]?.name }}")
            val m = Reel(history, Scout(tube.music, Shows(Kv.Mem())), tube.music, Clock.Sys).mix(p)
            println("reel seeds ${m?.seeds?.map { it.name }} items=${m?.items?.size}")
            m?.items?.forEach { println("  reel ${it.track.title} | ${it.track.ms?.div(60_000)}min | why ${it.why?.name}") }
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
