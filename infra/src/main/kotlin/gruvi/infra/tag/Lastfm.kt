package gruvi.infra.tag

import gruvi.infra.yt.arr
import gruvi.infra.yt.get
import gruvi.infra.yt.str
import gruvi.tag.Tag
import gruvi.tag.Tags
import gruvi.track.Artist
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json

class Lastfm(
    private val http: HttpClient,
    private val key: String,
) : Tags {
    override suspend fun of(a: Artist): List<Tag> {
        val r =
            http.get(BASE) {
                parameter("method", "artist.gettoptags")
                parameter("artist", a.name)
                parameter("autocorrect", 1)
                parameter("api_key", key)
                parameter("format", "json")
            }
        if (!r.status.isSuccess()) return emptyList()
        return Json
            .parseToJsonElement(r.bodyAsText())["toptags"]["tag"]
            .arr
            .orEmpty()
            .mapNotNull { t -> t["name"].str?.let { Tag(it, t["count"].str?.toDoubleOrNull() ?: 0.0) } }
    }

    private companion object {
        const val BASE = "https://ws.audioscrobbler.com/2.0/"
    }
}
