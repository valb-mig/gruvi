package gruvi.jvm.lyric

import gruvi.jvm.yt.str
import gruvi.lyric.Lrc
import gruvi.lyric.Lyric
import gruvi.lyric.Lyrics
import gruvi.track.Track
import gruvi.track.bare
import gruvi.util.soft
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlin.math.abs

class Lrclib(private val http: HttpClient) : Lyrics {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun of(t: Track): Lyric {
        val name = bare(t.title)
        val by = t.artists.firstOrNull()?.name.orEmpty()
        val sec = t.ms?.div(1000)
        val hit = soft { exact(name, by, t.album?.title, sec) }
        if (hit?.synced() != null) return pick(hit)
        val found = soft { search(name, by, sec) }?.takeIf { hit == null || (it.synced() != null && it.near(sec)) }
        return (found ?: hit)?.let(::pick) ?: Lyric.None
    }

    private suspend fun exact(name: String, by: String, album: String?, sec: Long?): JsonObject? {
        val r =
            http.get("$BASE/get") {
                header("User-Agent", AGENT)
                parameter("track_name", name)
                parameter("artist_name", by)
                album?.let { parameter("album_name", bare(it)) }
                sec?.let { parameter("duration", it) }
            }
        if (!r.status.isSuccess()) return null
        return json.parseToJsonElement(r.bodyAsText()) as? JsonObject
    }

    private suspend fun search(name: String, by: String, sec: Long?): JsonObject? {
        val r =
            http.get("$BASE/search") {
                header("User-Agent", AGENT)
                parameter("track_name", name)
                parameter("artist_name", by)
            }
        if (!r.status.isSuccess()) return null
        val all = json.parseToJsonElement(r.bodyAsText()).jsonArray.mapNotNull { it as? JsonObject }
        val near = all.filter { it.synced() != null }.ifEmpty { all }
        return near.minByOrNull { abs((it.num("duration") ?: 0.0) - (sec ?: 0L).toDouble()) }
    }

    private fun pick(o: JsonObject): Lyric {
        o.synced()?.let { Lrc.parse(it).takeIf { l -> l.isNotEmpty() }?.let { l -> return Lyric.Synced(l) } }
        return o["plainLyrics"].str?.takeIf { it.isNotBlank() }?.let(Lyric::Plain) ?: Lyric.None
    }

    private fun JsonObject.synced() = this["syncedLyrics"].str?.takeIf { it.isNotBlank() }

    private fun JsonObject.near(sec: Long?) = sec == null || abs((num("duration") ?: 0.0) - sec) <= SLACK

    private fun JsonObject.num(k: String) = (this[k] as JsonElement?).str?.toDoubleOrNull()

    private companion object {
        const val BASE = "https://lrclib.net/api"
        const val AGENT = "gruvi/0.1 (personal player)"
        const val SLACK = 3
    }
}
