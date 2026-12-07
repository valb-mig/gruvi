package gruvi.jvm.yt

import gruvi.track.Album
import gruvi.track.Art
import gruvi.track.Artist
import gruvi.track.Track
import gruvi.track.Track.Kind
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

internal object Parse {
    data class Meta(
        val artists: List<Artist>,
        val album: Album?,
        val ms: Long?,
        val year: Int?,
    )

    private val clock = Regex("^(?:(\\d+):)?(\\d{1,2}):(\\d{2})$")
    private val year = Regex("^(19|20)\\d{2}$")
    private val noise =
        setOf("song", "video", "episode", "album", "single", "ep", "playlist", "artist", "profile", "podcast")

    fun dur(s: String): Long? {
        val m = clock.matchEntire(s.trim()) ?: return null
        val (h, mm, ss) = m.destructured
        return ((h.toLongOrNull() ?: 0) * 3600 + mm.toLong() * 60 + ss.toLong()) * 1000
    }

    fun art(e: JsonElement?): Art? =
        e
            .find("thumbnails")
            .arr
            ?.lastOrNull()["url"]
            .str
            ?.let(::Art)

    fun kind(e: JsonElement?, fallback: Kind): Kind {
        val t = e.find("musicVideoType").str ?: return fallback
        return when (t) {
            "MUSIC_VIDEO_TYPE_ATV" -> Kind.Topic
            "MUSIC_VIDEO_TYPE_OMV" -> Kind.Clip
            "MUSIC_VIDEO_TYPE_UGC" -> Kind.Upload
            else -> if ("LIVE" in t) Kind.Live else Kind.Other
        }
    }

    fun explicit(e: JsonElement?): Boolean =
        (e["badges"] ?: e["subtitleBadges"]).all("iconType").any { it.str == "MUSIC_EXPLICIT_BADGE" }

    fun meta(runs: List<JsonObject>): Meta {
        val artists = mutableListOf<Artist>()
        val loose = mutableListOf<String>()
        var album: Album? = null
        var ms: Long? = null
        var yr: Int? = null
        runs.forEach { r ->
            val t = r["text"].str?.trim().orEmpty()
            if (t.isEmpty() || t == "•" || t == "&" || t == ",") return@forEach
            val nav = r.at("navigationEndpoint", "browseEndpoint")
            val id = nav["browseId"].str
            val page = nav.find("pageType").str.orEmpty()
            when {
                id != null && ("ARTIST" in page || "USER_CHANNEL" in page || id.startsWith("UC")) ->
                    artists += Artist(Artist.Id(id), t)
                id != null && ("ALBUM" in page || id.startsWith("MPRE")) -> album = Album(Album.Id(id), t)
                clock.matches(t) -> ms = dur(t)
                year.matches(t) -> yr = t.toInt()
                else ->
                    t
                        .split(" • ")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .forEach { loose += it }
            }
        }
        loose.firstOrNull { year.matches(it) }?.let { yr = yr ?: it.toInt() }
        if (artists.isEmpty()) {
            loose
                .firstOrNull {
                    !year.matches(it) &&
                        it.lowercase() !in noise &&
                        !it.endsWith("views") &&
                        !it.endsWith("plays")
                }?.let { artists += Artist(null, it) }
        }
        return Meta(artists, album, ms, yr)
    }

    private fun col(r: JsonElement?, i: Int) =
        r["flexColumns"].arr?.getOrNull(i).at("musicResponsiveListItemFlexColumnRenderer", "text")

    private fun browse(r: JsonElement?) = r.at("navigationEndpoint", "browseEndpoint")

    fun row(r: JsonElement?, fallback: Kind = Kind.Topic): Track? {
        val cols = r["flexColumns"].arr ?: return null
        val title = col(r, 0).text() ?: return null
        val id =
            r.at("playlistItemData", "videoId").str
                ?: r["overlay"].find("watchEndpoint")["videoId"].str
                ?: col(r, 0).find("watchEndpoint")["videoId"].str
                ?: return null
        val m = meta((1 until cols.size).flatMap { col(r, it).runs() })
        val fixed =
            r["fixedColumns"]
                .arr
                ?.firstOrNull()
                .at("musicResponsiveListItemFixedColumnRenderer", "text")
                .text()
        return Track(
            id = Track.Id(id),
            title = title,
            artists = m.artists,
            album = m.album,
            ms = m.ms ?: fixed?.let(::dur),
            art = art(r["thumbnail"]),
            kind = kind(r, fallback),
            explicit = explicit(r),
        )
    }

    fun artistRow(r: JsonElement?): Artist? {
        val id = browse(r)["browseId"].str ?: return null
        val name = col(r, 0).text() ?: return null
        return Artist(Artist.Id(id), name, art(r["thumbnail"]))
    }

    fun albumRow(r: JsonElement?): Album? {
        val id = browse(r)["browseId"].str ?: return null
        val title = col(r, 0).text() ?: return null
        val m = meta(col(r, 1).runs())
        return Album(Album.Id(id), title, m.artists, m.year, art(r["thumbnail"]))
    }

    fun album(r: JsonElement?): Album? {
        val nav = browse(r)
        val id = nav["browseId"].str ?: return null
        val page = nav.find("pageType").str.orEmpty()
        if ("ALBUM" !in page && !id.startsWith("MPRE")) return null
        val m = meta(r["subtitle"].runs())
        return Album(Album.Id(id), r["title"].text() ?: return null, m.artists, m.year, art(r["thumbnailRenderer"]))
    }

    fun clip(
        r: JsonElement?,
        who: Artist,
    ): Track? {
        val id = r.find("watchEndpoint")["videoId"].str ?: return null
        val title = r["title"].text() ?: return null
        return Track(Track.Id(id), title, listOf(who), art = art(r["thumbnailRenderer"]), kind = Kind.Upload)
    }

    fun artist(r: JsonElement?): Artist? {
        val nav = browse(r)
        val id = nav["browseId"].str ?: return null
        val page = nav.find("pageType").str.orEmpty()
        if ("ARTIST" !in page && !id.startsWith("UC")) return null
        return Artist(Artist.Id(id), r["title"].text() ?: return null, art(r["thumbnailRenderer"]))
    }

    fun panel(r: JsonElement?, fallback: Kind = Kind.Other): Track? {
        val id = r["videoId"].str ?: return null
        val title = r["title"].text() ?: return null
        val long = meta(r["longBylineText"].runs())
        val m =
            if (long.artists.isEmpty()) {
                meta(r["shortBylineText"].runs()).let {
                    it.copy(
                        album =
                        it.album ?: long.album,
                    )
                }
            } else {
                long
            }
        return Track(
            id = Track.Id(id),
            title = title,
            artists = m.artists,
            album = m.album,
            ms = r["lengthText"].text()?.let(::dur),
            art = art(r["thumbnail"]),
            kind = kind(r, fallback),
            explicit = explicit(r),
        )
    }

    fun entry(e: JsonElement?): Track? =
        panel(
            e["playlistPanelVideoRenderer"]
                ?: e.at("playlistPanelVideoWrapperRenderer", "primaryRenderer", "playlistPanelVideoRenderer"),
        )

    fun counterparts(e: JsonElement?): List<Track> =
        e
            .at("playlistPanelVideoWrapperRenderer", "counterpart")
            .arr
            ?.mapNotNull { panel(it.at("counterpartRenderer", "playlistPanelVideoRenderer")) }
            .orEmpty()

    fun queue(e: JsonElement?): List<JsonElement> = e.find("playlistPanelRenderer")["contents"].arr.orEmpty()
}
