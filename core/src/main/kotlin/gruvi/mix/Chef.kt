package gruvi.mix

import gruvi.catalog.Catalog
import gruvi.event.Event
import gruvi.graph.Graph
import gruvi.graph.Group
import gruvi.graph.Groups
import gruvi.graph.Links
import gruvi.taste.History
import gruvi.taste.Profile
import gruvi.time.Clock
import gruvi.track.Artist
import gruvi.track.Track
import gruvi.util.soft
import kotlinx.coroutines.delay

class Chef(
    private val history: History,
    private val links: Links,
    private val catalog: Catalog,
    private val store: Mixes,
    private val clock: Clock,
    private val novelty: () -> Double,
) {
    data class Look(
        val groups: List<Cluster>,
        val artists: List<Row>,
    ) {
        data class Cluster(val artists: List<Artist>, val share: Double, val daily: Boolean)

        data class Row(val artist: Artist, val phase: Double, val now: Double, val anchored: Boolean)
    }

    private data class State(val events: List<Event>, val p: Profile, val g: Graph)

    suspend fun cook() {
        grow(state().p.top(GROW))
        val s = state()
        val groups = Groups.daily(Groups.of(s.p, s.g))
        val pages = mutableMapOf<Artist.Id, List<Track>>()
        val dailies =
            groups.mapIndexedNotNull { i, gr ->
                val items = Blend.daily(gr, s.p, s.g, pool(gr, s, pages), novelty(), seed(s.p.at, i))
                items.takeIf { it.size >= MIN }?.let {
                    Mix("daily$i", Mix.Kind.Daily, gr.members.take(3).mapNotNull(s.p.who::get), it, s.p.at)
                }
            }
        val extra = listOfNotNull(Picks.repeat(s.events, s.p), Picks.again(s.p))
        store.save(dailies + extra, hints(s))
    }

    suspend fun touch(a: Artist) {
        val id = a.id ?: return
        if (!stale(id)) return
        soft { links.put(id, catalog.artist(id).related, clock.now()) } ?: return
        refresh()
    }

    suspend fun refresh() = store.hints(hints(state()))

    suspend fun look(): Look {
        val s = state()
        val all = Groups.of(s.p, s.g)
        val daily = Groups.daily(all).toSet()
        val clusters = all.take(8).map { c -> Look.Cluster(c.members.mapNotNull(s.p.who::get), c.share, c in daily) }
        val rows =
            s.p.top(40).mapNotNull { a ->
                s.p.who[a]?.let { Look.Row(it, s.p.phase[a] ?: 0.0, s.p.now[a] ?: 0.0, a in s.p.anchor) }
            }
        return Look(clusters, rows)
    }

    suspend fun stale(): Boolean = store.made()?.let { clock.now() - it > Profile.DAY } ?: true

    private suspend fun state(): State {
        val at = clock.now()
        val ev = history.events(at - YEAR)
        val p = Profile.of(ev, history.kept(), at)
        return State(ev, p, Graph(links.edges() + Graph.pairs(ev)))
    }

    private suspend fun stale(a: Artist.Id): Boolean = links.seen(a)?.let { clock.now() - it > WEEK } ?: true

    private suspend fun grow(ids: List<Artist.Id>) {
        ids.filter { stale(it) }.take(GROW).forEach { a ->
            soft { links.put(a, catalog.artist(a).related, clock.now()) }
            delay(PACE)
        }
    }

    private suspend fun hints(s: State): List<Hint> {
        val near = s.p.top(30).flatMap { s.g.near(it).keys }.filter { !s.p.known(it) }.toSet()
        return Picks.hints(s.p, s.g, links.who(near) + s.p.who)
    }

    private suspend fun pool(gr: Group, s: State, pages: MutableMap<Artist.Id, List<Track>>): List<Track> {
        val own = gr.members.toSet()
        val seeds =
            s.p.songs.entries
                .sortedByDescending { it.value }
                .mapNotNull { s.p.tracks[it.key] }
                .filter { it.artists.firstOrNull()?.id in own }
                .take(SEEDS)
        val near =
            gr.members
                .flatMap { m -> s.g.near(m).entries }
                .filter { it.key !in own }
                .sortedByDescending { it.value }
                .map { it.key }
                .distinct()
                .take(NEAR)
        val tops = (gr.members.take(2) + near).flatMap { a -> pages.getOrPut(a) { soft { catalog.artist(a).top }.orEmpty() } }
        val radio = seeds.flatMap { soft { catalog.radio(it.id) }.orEmpty() }
        return radio + tops
    }

    private fun seed(at: Long, i: Int) = at / Profile.DAY * 31 + i

    private companion object {
        const val YEAR = 365 * Profile.DAY
        const val WEEK = 7 * Profile.DAY
        const val GROW = 15
        const val PACE = 400L
        const val SEEDS = 3
        const val NEAR = 3
        const val MIN = 10
    }
}
