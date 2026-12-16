package gruvi.mix

import gruvi.catalog.Catalog
import gruvi.catalog.Found
import gruvi.catalog.Link
import gruvi.catalog.Photos
import gruvi.catalog.Rank
import gruvi.catalog.Scope
import gruvi.event.Event
import gruvi.graph.Graph
import gruvi.graph.Group
import gruvi.graph.Groups
import gruvi.graph.Links
import gruvi.lib.Lib
import gruvi.share.Guest
import gruvi.share.Guests
import gruvi.share.Portrait
import gruvi.share.with
import gruvi.show.Reel
import gruvi.tag.Genres
import gruvi.tag.Labels
import gruvi.tag.Tag
import gruvi.tag.Tags
import gruvi.taste.History
import gruvi.taste.Moment
import gruvi.taste.Profile
import gruvi.taste.Trend
import gruvi.time.Clock
import gruvi.time.Week
import gruvi.track.Album
import gruvi.track.Art
import gruvi.track.Artist
import gruvi.track.Track
import gruvi.util.soft
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import java.time.DayOfWeek
import kotlin.random.Random

class Chef(
    private val history: History,
    private val links: Links,
    private val catalog: Catalog,
    private val photos: Photos,
    private val store: Mixes,
    private val lib: Lib,
    private val drops: Drops,
    private val labels: Labels,
    private val tags: Tags?,
    private val clock: Clock,
    private val reel: Reel?,
    private val guests: Guests?,
    private val novelty: () -> Double,
) {
    private var ran = 0L
    private var cooked = false
    private var seen: Long? = null

    data class Look(
        val groups: List<Cluster>,
        val artists: List<Row>,
    ) {
        data class Cluster(val artists: List<Artist>, val share: Double, val daily: Boolean, val genre: String?, val mix: Mix?)

        data class Row(val artist: Artist, val phase: Double, val anchored: Boolean, val genre: String?, val trend: Trend)
    }

    private data class State(val events: List<Event>, val p: Profile, val g: Graph, val own: Profile = p)

    private class Pages(
        private val catalog: Catalog,
        private val photos: Photos,
    ) {
        private val map = mutableMapOf<Artist.Id, Artist.Page?>()

        suspend fun of(a: Artist.Id): Artist.Page? = map.getOrPut(a) {
            soft { catalog.artist(a) }?.also { photos.learn(listOf(it.artist)) }
        }

        suspend fun top(a: Artist.Id): List<Track> = of(a)?.top.orEmpty()
    }

    private var taste: Pair<Long, Map<Artist.Id, Double>>? = null

    suspend fun cook() {
        cooked = true
        grow(state().p.top(GROW))
        val s = state()
        val at = s.p.at
        val off = clock.off(at)
        val prev = store.mixes().first()
        val pages = Pages(catalog, photos)
        val groups = Groups.daily(Groups.of(s.p, s.g))
        val hints = hints(s, WIDE)
        label(s.p.who + hints.mapNotNull { h -> h.artist.id?.let { it to h.artist } }, s.p.top(TAGS) + hints.mapNotNull { it.artist.id })
        val lab = labels.all()
        val dailies =
            groups.mapIndexedNotNull { i, gr ->
                val items = Blend.daily(gr, s.p, s.g, pool(gr, s, pages), novelty(), seed(at, i))
                items.takeIf { it.size >= MIN }?.let {
                    val name = Genres.name(gr.members, s.p, lab)
                    Mix("daily$i", Mix.Kind.Daily, gr.members.take(3).mapNotNull(s.p.who::get), it, at, name = name)
                }
            }
        val weekly = prev.kept(Mix.Kind.Weekly, Week.since(at, off, DayOfWeek.MONDAY)) ?: weekly(s, hints, pages)
        val fresh = prev.kept(Mix.Kind.Fresh, Week.since(at, off, DayOfWeek.FRIDAY)) ?: fresh(s, pages)
        val styles = prev.filter {
            it.kind == Mix.Kind.Style && it.made >= Week.since(at, off, DayOfWeek.MONDAY)
        }.ifEmpty { styles(s, pages, lab) }
        val duos = guests?.all()?.first().orEmpty().mapNotNull { g -> soft { duo(s, g, pages) } }
        val extra = listOfNotNull(weekly, fresh, Picks.repeat(s.events, s.p), Picks.again(s.p), soft { reel?.mix(s.p) }) + duos
        val all = day(s, prev, pages) + dailies + extra + styles + based(s, pages)
        store.save(faces(all), hints.take(HINTS), Genres.suggest(s.p, hints, lab))
    }

    suspend fun now() {
        val prev = store.mixes().first()
        val pages = Pages(catalog, photos)
        val fresh = faces(day(state(), prev, pages))
        prev.filter { m -> m.kind in DAY && fresh.none { it.id == m.id } }.forEach { store.drop(it.id) }
        fresh.forEach { store.put(it) }
    }

    suspend fun late(): Boolean {
        val at = clock.now()
        val part = Moment.of(at, clock.off(at)).part
        return at - ran > MOMENT || part != Moment.of(ran, clock.off(ran)).part || session(history.events(at - LIVE), at) != seen
    }

    suspend fun touch(a: Artist) {
        val id = a.id ?: return
        if (!stale(id)) return
        soft { links.put(id, catalog.artist(id).related, clock.now()) } ?: return
        refresh()
    }

    suspend fun refresh() = store.hints(hints(state(), HINTS))

    suspend fun extend(base: List<Track>, n: Int = EXTEND): List<Track> {
        val s = state()
        return Discover.around(base, pool(base, s, Pages(catalog, photos)), s.p, n, clock.now()).map { it.track }
    }

    suspend fun rank(list: List<Track>): List<Track> = Rank.songs(list, affinity())

    suspend fun rankArtists(list: List<Artist>): List<Artist> = Rank.artists(list, affinity())

    suspend fun find(
        q: String,
        scope: Scope,
    ): Found =
        coroutineScope {
            val link = Link.id(q)
            if (link != null) return@coroutineScope Found(songs = listOfNotNull(soft { catalog.track(link) }))
            when (scope) {
                Scope.All -> {
                    val songs = async { soft { rank(catalog.songs(q)) }.orEmpty() }
                    val artists = async { soft { rankArtists(catalog.artists(q)) }.orEmpty() }
                    val albums = async { soft { catalog.albums(q) }.orEmpty() }
                    val hints = async { soft { catalog.hints(q) }.orEmpty() }
                    Found(songs.await(), artists.await(), albums.await(), hints = hints.await())
                }
                Scope.Songs -> Found(songs = soft { rank(catalog.songs(q)) }.orEmpty())
                Scope.Artists -> Found(artists = soft { rankArtists(catalog.artists(q)) }.orEmpty())
                Scope.Albums -> Found(albums = soft { catalog.albums(q) }.orEmpty())
                Scope.Videos -> Found(videos = soft { catalog.videos(q) }.orEmpty())
            }
        }

    suspend fun look(): Look {
        val s = state()
        val p = s.own
        val all = Groups.of(p, s.g)
        val daily = Groups.daily(all).toSet()
        val lab = labels.all()
        val mixes = store.mixes().first().filter { it.kind == Mix.Kind.Daily || it.kind == Mix.Kind.Style }
        val shown = lib.artists().first().mapNotNull { x -> x.id?.let { id -> x.art?.let { id to it } } }.toMap()
        val heard = covers(p)
        val who = { a: Artist.Id -> p.who[a]?.let { it.copy(art = shown[a] ?: it.art ?: heard[a]) } }
        val clusters =
            all.take(8).map { c ->
                Look.Cluster(c.members.mapNotNull(who), c.share, c in daily, Genres.name(c.members, p, lab), of(c.members, mixes))
            }
        val genre = clusters.flatMap { c -> c.artists.mapNotNull { a -> a.id?.let { it to c.genre } } }.toMap()
        val top = p.top(40)
        val trend = Trend.of(p, top)
        val rows =
            top.mapNotNull { a ->
                who(a)?.let { Look.Row(it, p.phase[a] ?: 0.0, a in p.anchor, genre[a], trend[a] ?: Trend.Flat) }
            }
        return Look(clusters, rows)
    }

    private suspend fun faces(list: List<Mix>): List<Mix> {
        photos.fill(list.flatMap { it.seeds })
        return list.map { m -> m.copy(seeds = photos.fill(m.seeds)) }
    }

    private fun covers(p: Profile): Map<Artist.Id, Art> =
        p.tracks.values
            .sortedByDescending { p.songs[it.id] ?: 0.0 }
            .mapNotNull { t -> t.art?.let { art -> t.artists.firstOrNull()?.id?.let { it to art } } }
            .distinctBy { it.first }
            .toMap()

    private fun of(
        members: List<Artist.Id>,
        mixes: List<Mix>,
    ): Mix? {
        val set = members.toSet()
        val own = mixes.filter { m -> m.seeds.count { it.id in set } * 2 > m.seeds.size }
        return own.firstOrNull { it.kind == Mix.Kind.Daily } ?: own.firstOrNull()
    }

    suspend fun stale(): Boolean =
        (!cooked && store.mixes().first().none { it.kind == Mix.Kind.Style }) ||
            store.made()?.let { clock.now() - it > Profile.DAY } ?: true

    private suspend fun affinity(): Map<Artist.Id, Double> {
        val now = clock.now()
        taste?.takeIf { now - it.first < FRESH_TASTE }?.let { return it.second }
        return Profile.of(history.events(now - YEAR), history.kept(), now).phase.also { taste = now to it }
    }

    suspend fun portrait(name: String): Guest {
        val at = clock.now()
        return Portrait.of(Profile.of(history.events(at - YEAR), history.kept(), at), name)
    }

    private suspend fun state(): State {
        val at = clock.now()
        val ev = history.events(at - YEAR)
        val own = Profile.of(ev, history.kept(), at)
        return State(ev, own.with(guests?.all()?.first().orEmpty()), Graph(links.edges() + Graph.pairs(ev)), own)
    }

    private suspend fun duo(
        s: State,
        g: Guest,
        pages: Pages,
    ): Mix? {
        val mine = s.own.top(DUO)
        val theirs = g.artists.mapNotNull { it.first.id }.take(DUO)
        val both = mine.filter { it in theirs }
        val rest = (mine - both.toSet()).zip(theirs - both.toSet()).flatMap { it.toList() }
        val seeds = (both + rest).distinct().take(DUO)
        val picks = seeds.map { pages.top(it).take(2) }
        val songs = g.songs.take(DUO)
        val items =
            (0 until maxOf(picks.maxOfOrNull { it.size } ?: 0, songs.size))
                .flatMap { i -> picks.mapNotNull { it.getOrNull(i) } + listOfNotNull(songs.getOrNull(i)) }
                .distinctBy { it.id }
                .take(TOP + DUO)
                .map { Item(it) }
        val who = seeds.mapNotNull { s.p.who[it] }
        return items.takeIf { it.size >= MIN }?.let { Mix("duo:${g.name}", Mix.Kind.Duo, who.take(3), it, s.p.at, name = g.name) }
    }

    private suspend fun stale(a: Artist.Id): Boolean = links.seen(a)?.let { clock.now() - it > WEEK } ?: true

    private suspend fun grow(ids: List<Artist.Id>) {
        ids.filter { stale(it) }.take(GROW).forEach { a ->
            soft { links.put(a, catalog.artist(a).related, clock.now()) }
            delay(PACE)
        }
    }

    private suspend fun label(who: Map<Artist.Id, Artist>, ids: List<Artist.Id>) {
        val api = tags ?: return
        ids
            .distinct()
            .filter { a -> labels.seen(a)?.let { clock.now() - it > MONTH } ?: true }
            .take(LABEL)
            .forEach { a ->
                val artist = who[a] ?: return@forEach
                soft { labels.put(a, Genres.clean(api.of(artist)), clock.now()) }
                delay(BEAT)
            }
    }

    private suspend fun hints(s: State, n: Int): List<Hint> {
        val near = s.p.top(30).flatMap { s.g.near(it).keys }.filter { !s.p.known(it) }.toSet()
        return Picks.hints(s.p, s.g, links.who(near) + s.p.who, n)
    }

    private fun session(
        events: List<Event>,
        at: Long,
    ): Long? = events.lastOrNull { Profile.weight(it.kind) > 0 && it.track != null }?.takeIf { at - it.at < LIVE }?.ctx?.session

    private suspend fun day(
        s: State,
        prev: List<Mix>,
        pages: Pages,
    ): List<Mix> {
        val at = s.p.at
        val parts =
            Day.today(at, clock.off(at)).mapNotNull { m ->
                prev.firstOrNull { it.kind == Mix.Kind.Part && it.name == m.key() && at - it.made < Profile.DAY }
                    ?: soft { part(s, m, pages) }
            }
        seen = session(s.events, at)
        ran = at
        return listOfNotNull(seen?.let { soft { live(s, it, pages) } }, Day.main(parts, at)) + parts
    }

    private suspend fun live(
        s: State,
        session: Long,
        pages: Pages,
    ): Mix? {
        val at = s.p.at
        val heard = s.events.filter { it.ctx.session == session && Profile.weight(it.kind) > 0 }.mapNotNull { it.track }
        val seeds = heard.distinctBy { it.id }.takeLast(2)
        val who = heard.asReversed().mapNotNull { it.artists.firstOrNull()?.id }.filter { it !in s.p.banned }.distinct().take(3)
        val fit = Moment.affinity(s.events, Moment.of(at, clock.off(at)), at).filterKeys { it !in s.p.banned }.toMutableMap()
        val top = fit.values.maxOrNull() ?: 1.0
        who.forEach { fit.merge(it, top, Double::plus) }
        val items = Now.build(s.p, fit, s.g, radio(seeds) + who.flatMap { pages.top(it) }, seed(at, 99))
        return items.takeIf {
            it.size >= MIN
        }?.let { Mix("now", Mix.Kind.Now, who.mapNotNull(s.p.who::get), it, at, ref = session.toString()) }
    }

    private suspend fun part(
        s: State,
        m: Moment,
        pages: Pages,
    ): Mix? {
        val at = s.p.at
        val fit = Moment.affinity(s.events, m, at).filterKeys { it !in s.p.banned }
        if (fit.isEmpty()) return null
        val tops = fit.entries.sortedByDescending { it.value }.map { it.key }.take(3)
        val seeds =
            s.events
                .filter { Profile.weight(it.kind) > 0 && m.near(Moment.of(it.at, it.off)) >= 1.0 }
                .mapNotNull { it.track }
                .filter { it.id !in s.p.hidden }
                .groupBy { it.id }
                .values
                .sortedByDescending { it.size }
                .take(2)
                .map { it.first() }
        val items = Now.build(s.p, fit, s.g, radio(seeds) + tops.flatMap { pages.top(it) }, seed(at, 90 + m.part.ordinal))
        return items.takeIf { it.size >= MIN }?.let {
            Mix("part:${m.part.name}", Mix.Kind.Part, tops.mapNotNull(s.p.who::get), it, at, name = m.key())
        }
    }

    private suspend fun styles(
        s: State,
        pages: Pages,
        lab: Map<Artist.Id, List<Tag>>,
    ): List<Mix> =
        Groups
            .of(s.p, s.g)
            .mapNotNull { gr -> Genres.name(gr.members, s.p, lab)?.let { gr to it } }
            .distinctBy { it.second }
            .take(STYLES)
            .mapIndexedNotNull { i, (gr, name) ->
                val items = Blend.daily(gr, s.p, s.g, pool(gr, s, pages, REACH), maxOf(novelty(), STYLE_NEW), seed(s.p.at, 50 + i), STYLE)
                items.takeIf {
                    it.size >= MIN
                }?.let { Mix("style$i", Mix.Kind.Style, gr.members.take(3).mapNotNull(s.p.who::get), it, s.p.at, name = name) }
            }

    private suspend fun weekly(s: State, hints: List<Hint>, pages: Pages): Mix? {
        val tops = hints.mapNotNull { h -> h.artist.id?.let { it to pages.top(it) } }.toMap()
        val items = Discover.weekly(s.p, hints, tops, seed(s.p.at, 7))
        return items.takeIf { it.size >= MIN }?.let { Mix("weekly", Mix.Kind.Weekly, hints.take(3).map { it.artist }, it, s.p.at) }
    }

    private suspend fun fresh(s: State, pages: Pages): Mix? {
        val (year, month) = Week.year(s.p.at, clock.off(s.p.at))
        val from = if (month == 1) year - 1 else year
        val who = (lib.artists().first().mapNotNull { it.id } + s.p.top(TOP)).distinct().take(WHO)
        val found =
            who.flatMap { a ->
                pages.of(a)?.let { it.singles + it.albums }.orEmpty().filter { (it.year ?: 0) >= from && it.id != null }
            }.distinctBy { it.id }
        val ids = found.mapNotNull { it.id?.v }
        val seen = drops.seen(ids)
        val fresh = found.filter { it.id!!.v !in seen }.take(DROPS)
        drops.mark(ids, s.p.at)
        val pagesOf = fresh.mapNotNull { a -> soft { catalog.album(a.id!!) }?.let { it.copy(album = it.album.withArtists(a)) } }
        val items = Discover.fresh(pagesOf, s.p)
        val seeds = fresh.flatMap { it.artists }.distinctBy { it.name }.take(3)
        return items.takeIf { it.size >= 3 }?.let { Mix("fresh", Mix.Kind.Fresh, seeds, it, s.p.at) }
    }

    private suspend fun based(s: State, pages: Pages): List<Mix> =
        lib.lists().first().filter { it.size >= BASE }.take(LISTS).mapNotNull { pl ->
            val base = lib.list(pl.id).first()
            val items = Discover.around(base, pool(base, s, pages), s.p, Discover.BASED, seed(s.p.at, pl.id.v.toInt()))
            items.takeIf { it.size >= MIN }?.let {
                val seeds = Discover.newcomers(base, it, SEEDS)
                Mix("based${pl.id.v}", Mix.Kind.Based, seeds, it, s.p.at, ref = pl.id.v.toString(), name = pl.name)
            }
        }

    private suspend fun pool(
        gr: Group,
        s: State,
        pages: Pages,
        reach: Int = 2,
    ): List<Track> {
        val own = gr.members.toSet()
        val seeds =
            s.p.songs.entries
                .sortedByDescending { it.value }
                .mapNotNull { s.p.tracks[it.key] }
                .filter { it.artists.firstOrNull()?.id in own }
                .take(SEEDS)
        return radio(seeds) + (gr.members.take(reach) + near(gr.members, own, s)).flatMap { pages.top(it) }
    }

    private suspend fun pool(base: List<Track>, s: State, pages: Pages): List<Track> {
        val own = base.mapNotNull { it.artists.firstOrNull()?.id }.toSet()
        val seeds = base.shuffled(Random(clock.now() / Profile.DAY)).take(2)
        return radio(seeds) + near(own.toList(), own, s).flatMap { pages.top(it) }
    }

    private fun near(members: List<Artist.Id>, own: Set<Artist.Id>, s: State): List<Artist.Id> =
        members
            .flatMap { m -> s.g.near(m).entries }
            .filter { it.key !in own }
            .sortedByDescending { it.value }
            .map { it.key }
            .distinct()
            .take(NEAR)

    private suspend fun radio(seeds: List<Track>): List<Track> = seeds.flatMap { soft { catalog.radio(it.id) }.orEmpty() }

    private fun List<Mix>.kept(
        kind: Mix.Kind,
        since: Long,
    ): Mix? = firstOrNull { it.kind == kind && it.made >= since }?.let { m -> m.copy(items = m.items.distinctBy { it.track.id }) }

    private fun Album.withArtists(a: Album): Album = if (artists.isEmpty()) copy(artists = a.artists) else this

    private fun seed(at: Long, i: Int) = at / Profile.DAY * 31 + i

    private companion object {
        const val YEAR = 365 * Profile.DAY
        const val WEEK = 7 * Profile.DAY
        const val FRESH_TASTE = 10 * 60_000L
        const val MOMENT = 4 * 3_600_000L
        const val MONTH = 30 * Profile.DAY
        const val TAGS = 40
        const val LABEL = 60
        const val BEAT = 220L
        const val SESSION = 30 * 60_000L
        const val GROW = 15
        const val PACE = 400L
        const val SEEDS = 3
        const val NEAR = 3
        const val MIN = 10
        const val HINTS = 12
        const val WIDE = 20
        const val EXTEND = 10
        const val TOP = 20
        const val WHO = 30
        const val DROPS = 8
        const val BASE = 5
        const val LISTS = 3
        const val DUO = 8
        const val LIVE = 2 * 3_600_000L
        val DAY = setOf(Mix.Kind.Now, Mix.Kind.Day, Mix.Kind.Part)
        const val STYLES = 6
        const val STYLE = 50
        const val STYLE_NEW = 0.25
        const val REACH = 5
    }
}
