package gruvi.jvm.kv

import gruvi.jvm.yt.arr
import gruvi.jvm.yt.get
import gruvi.jvm.yt.str
import gruvi.show.Cast
import gruvi.show.Casts
import gruvi.show.Cue
import gruvi.track.Artist
import gruvi.track.Track
import gruvi.util.soft
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

class Shows(
    private val kv: Kv,
) : Casts {
    override suspend fun get(id: Track.Id): Cast? = kv.get(key(id))?.let { soft { decode(it) } }

    override suspend fun put(
        id: Track.Id,
        c: Cast,
    ) = kv.set(key(id), encode(c))

    private fun key(id: Track.Id) = "show.${id.v}"

    private fun encode(c: Cast): String =
        buildJsonObject {
            putJsonArray("artists") {
                c.artists.forEach { a ->
                    addJsonObject {
                        put("id", a.id?.v)
                        put("name", a.name)
                    }
                }
            }
            putJsonArray("cues") {
                c.cues.forEach { q ->
                    addJsonObject {
                        put("title", q.title)
                        put("at", q.at)
                    }
                }
            }
        }.toString()

    private fun decode(s: String): Cast {
        val o = Json.parseToJsonElement(s)
        return Cast(
            o["artists"].arr.orEmpty().mapNotNull { a ->
                a["name"].str?.let { Artist(a["id"].str?.let(Artist::Id), it) }
            },
            o["cues"].arr.orEmpty().mapNotNull { q ->
                q["title"].str?.let { Cue(it, q["at"].str?.toLongOrNull()) }
            },
        )
    }
}
