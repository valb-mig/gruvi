package gruvi.infra.codec

import gruvi.track.Album
import gruvi.track.Art
import gruvi.track.Artist
import gruvi.track.Track
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

private fun obj(vararg pairs: Pair<String, JsonElement?>) = JsonObject(pairs.mapNotNull { (k, v) -> v?.let { k to it } }.toMap())

private fun JsonObject.s(k: String) = this[k]?.jsonPrimitive?.contentOrNull

private fun List<Artist>.tree() = JsonArray(map { obj("n" to JsonPrimitive(it.name), "i" to it.id?.let { i -> JsonPrimitive(i.v) }) })

private fun JsonElement.artists() =
    jsonArray.map { e ->
        val o = e.jsonObject
        Artist(o.s("i")?.let(Artist::Id), o.s("n").orEmpty())
    }

fun List<Artist>.json(): String = tree().toString()

fun artists(json: String): List<Artist> = runCatching { Json.parseToJsonElement(json).artists() }.getOrDefault(emptyList())

fun Track.json(): String =
    obj(
        "i" to JsonPrimitive(id.v),
        "t" to JsonPrimitive(title),
        "a" to artists.tree(),
        "bi" to album?.id?.let { JsonPrimitive(it.v) },
        "bt" to album?.title?.let(::JsonPrimitive),
        "ms" to ms?.let(::JsonPrimitive),
        "art" to art?.url?.let(::JsonPrimitive),
        "k" to JsonPrimitive(kind.name),
        "x" to JsonPrimitive(explicit),
    ).toString()

fun track(json: String): Track? =
    runCatching {
        val o = Json.parseToJsonElement(json).jsonObject
        Track(
            id = Track.Id(o.s("i")!!),
            title = o.s("t").orEmpty(),
            artists = o["a"]?.artists().orEmpty(),
            album = o.s("bt")?.let { Album(o.s("bi")?.let(Album::Id), it) },
            ms = o["ms"]?.jsonPrimitive?.longOrNull,
            art = o.s("art")?.let(::Art),
            kind = runCatching { Track.Kind.valueOf(o.s("k")!!) }.getOrDefault(Track.Kind.Other),
            explicit = o["x"]?.jsonPrimitive?.booleanOrNull ?: false,
        )
    }.getOrNull()
