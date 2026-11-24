package gruvi.source

import gruvi.track.Artist
import gruvi.track.Track
import gruvi.track.Track.Kind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PickTest {
    private fun t(
        id: String,
        title: String,
        kind: Kind,
        ms: Long? = 200_000,
        by: String = "Deftones",
    ) = Track(Track.Id(id), title, listOf(Artist(null, by)), ms = ms, kind = kind)

    private val clip = t("clip", "Change (In the House of Flies) (Official Music Video)", Kind.Clip, 245_000)
    private val topic = t("topic", "Change (In the House of Flies)", Kind.Topic, 300_000)

    @Test
    fun topicStays() {
        assertEquals(topic, Pick.best(topic, listOf(clip)))
    }

    @Test
    fun clipBecomesTopic() {
        assertEquals(topic.id, Pick.best(clip, listOf(clip, topic)).id)
    }

    @Test
    fun bracketsAndArtistPrefixIgnored() {
        val up = t("up", "Deftones - My Own Summer (Shove It) [HD]", Kind.Upload, by = "randomuser")
        val top = t("top", "My Own Summer (Shove It)", Kind.Topic)
        assertTrue(Pick.same(top, up))
    }

    @Test
    fun liveIsNotStudio() {
        val live = t("live", "Change (Live)", Kind.Topic)
        val studio = t("studio", "Change", Kind.Topic)
        assertFalse(Pick.same(studio, live))
    }

    @Test
    fun spedUpIsNotOriginal() {
        val fast = t("fast", "Change sped up", Kind.Upload)
        val orig = t("orig", "Change", Kind.Topic)
        assertFalse(Pick.same(orig, fast))
    }

    @Test
    fun accentedMarkAnyCase() {
        val ac = t("ac", "Tempo Perdido (ACÚSTICO)", Kind.Upload, by = "Legião Urbana")
        val orig = t("orig", "Tempo Perdido", Kind.Topic, by = "Legião Urbana")
        assertFalse(Pick.same(orig, ac))
    }

    @Test
    fun markInsideWordIgnored() {
        val a = t("a", "Recoverão", Kind.Topic)
        val b = t("b", "Recoverão (Official Video)", Kind.Clip)
        assertTrue(Pick.same(a, b))
    }

    @Test
    fun aliveIsNotLive() {
        val a = t("a", "Alive", Kind.Topic, by = "Pearl Jam")
        val b = t("b", "Alive (Official Video)", Kind.Clip, by = "Pearl Jam")
        assertTrue(Pick.same(a, b))
    }

    @Test
    fun farDurationRejected() {
        val a = t("a", "Change", Kind.Topic, 200_000)
        val b = t("b", "Change", Kind.Clip, 600_000)
        assertFalse(Pick.same(a, b))
    }

    @Test
    fun otherArtistRejected() {
        val a = t("a", "Change", Kind.Topic, by = "Deftones")
        val b = t("b", "Change", Kind.Topic, by = "Tracy Chapman")
        assertFalse(Pick.same(a, b))
    }

    @Test
    fun rankOrdersByKind() {
        val up = t("up", "Change (In the House of Flies)", Kind.Upload, 300_000)
        val r = Pick.rank(clip, listOf(up, topic))
        assertEquals(listOf("topic", "clip", "up"), r.map { it.id.v })
    }

    @Test
    fun noTopicKeepsClip() {
        val up = t("up", "Change (In the House of Flies)", Kind.Upload, 245_000)
        assertEquals(clip, Pick.best(clip, listOf(up)))
    }

    @Test
    fun tierFollowsNetwork() {
        assertEquals(Tier.Eco, Tier.Auto.on(metered = true))
        assertEquals(Tier.Max, Tier.Auto.on(metered = false))
        assertEquals(Tier.Max, Tier.Max.on(metered = true))
    }
}
