package gruvi.infra

import gruvi.event.Ctx.From
import gruvi.infra.media.Deck
import gruvi.infra.media.Feed
import gruvi.infra.media.Proxy
import gruvi.jvm.media.Line
import gruvi.source.Resolve
import gruvi.source.Tier
import gruvi.time.Clock
import kotlinx.coroutines.runBlocking
import org.junit.Assume
import org.junit.Before
import org.junit.Test

class LiveTest {
    @Before
    fun gate() = Assume.assumeTrue(System.getProperty("live") == "1")

    @Test
    fun plays() =
        runBlocking {
            val infra = Infra(Clock.Sys, "", "0")
            infra.warm()
            val resolve = Resolve(infra.pins, infra.catalog)
            val line = Line(resolve, infra.streams, infra.catalog, infra.kv) { Tier.Max }
            val feed = Feed(infra.ok, line, infra.cache, infra.vault)
            val proxy = Proxy(feed)
            val deck = Deck(infra.mpv(15), infra.mpv(15), proxy) { 0 }
            deck.listen(
                object : Deck.Ear {
                    override fun phase(p: Deck.Phase) = println("phase $p")

                    override fun failed(
                        id: String,
                        error: String?,
                    ) = println("failed $id $error ${feed.fault(id)}")
                },
            )
            val t = infra.catalog.songs("deftones digital bath").first()
            println("track ${t.id.v} ${t.title}")
            deck.play(listOf(t), 0, From.Search)
            repeat(8) {
                Thread.sleep(1_000)
                println(
                    "now ${deck.now.value.playing} loading=${deck.now.value.loading} pos=${deck.pos()} len=${deck.now.value.len} src=${line.playing.value?.stream?.fmt}",
                )
            }
            deck.seek(60_000)
            Thread.sleep(2_000)
            println("after seek pos=${deck.pos()}")
            deck.close()
            proxy.close()
        }
}
