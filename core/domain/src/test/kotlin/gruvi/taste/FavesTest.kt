package gruvi.taste

import gruvi.event.Ctx
import gruvi.event.Event
import gruvi.event.Event.Kind
import gruvi.track.Artist
import gruvi.track.Track
import kotlin.test.Test
import kotlin.test.assertEquals

class FavesTest {
    private val limp = Artist(Artist.Id("UClimp"), "Limp Bizkit")
    private val other = Artist(Artist.Id("UCother"), "Other")
    private val ctx = Ctx(1, Ctx.Out.Other, Ctx.From.Search)

    private fun t(
        id: String,
        by: Artist = limp,
    ) = Track(Track.Id(id), id, listOf(by))

    private fun e(
        k: Kind,
        t: Track,
    ) = Event(k, 0, 0, ctx, t)

    @Test
    fun ranksRepeatedAndLikedAboveOneOffs() {
        val rollin = t("rollin")
        val stuff = t("stuff")
        val once = t("once")
        val skipped = t("skipped")
        val hidden = t("hidden")
        val elsewhere = t("elsewhere", other)
        val events =
            listOf(
                e(Kind.Full, rollin),
                e(Kind.Full, rollin),
                e(Kind.Repeat, rollin),
                e(Kind.Like, stuff),
                e(Kind.Full, once),
                e(Kind.Full, skipped),
                e(Kind.Skip, skipped),
                e(Kind.Skip, skipped),
                e(Kind.Like, hidden),
                e(Kind.Less, hidden),
                e(Kind.Like, elsewhere),
            )
        assertEquals(listOf("rollin", "stuff", "once"), Faves.rank(events, limp.id!!).map { it.id.v })
    }
}
