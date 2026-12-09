package gruvi.jvm.codec

import gruvi.mix.Item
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

internal fun obj(vararg pairs: Pair<String, JsonElement?>) = JsonObject(pairs.mapNotNull { (k, v) -> v?.let { k to it } }.toMap())

internal fun JsonObject.s(k: String) = this[k]?.jsonPrimitive?.contentOrNull

private fun Artist.tree() =
    obj(
        "n" to JsonPrimitive(name),
        "i" to id?.let { JsonPrimitive(it.v) },
        "art" to art?.let { JsonPrimitive(it.url) },
    )

internal fun JsonObject.artist() = Artist(s("i")?.let(Artist::Id), s("n").orEmpty(), s("art")?.let(::Art))

private fun List<Artist>.tree() = JsonArray(map { it.tree() })

private fun JsonElement.artists() = jsonArray.map { it.jsonObject.artist() }

internal fun Track.tree() =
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
    )

internal fun JsonObject.track() =
    Track(
        id = Track.Id(s("i")!!),
        title = s("t").orEmpty(),
        artists = this["a"]?.artists().orEmpty(),
        album = s("bt")?.let { Album(s("bi")?.let(Album::Id), it) },
        ms = this["ms"]?.jsonPrimitive?.longOrNull,
        art = s("art")?.let(::Art),
        kind = runCatching { Track.Kind.valueOf(s("k")!!) }.getOrDefault(Track.Kind.Other),
        explicit = this["x"]?.jsonPrimitive?.booleanOrNull ?: false,
    )

internal inline fun <T> read(json: String, fallback: T, block: (JsonElement) -> T): T =
    runCatching { block(Json.parseToJsonElement(json)) }.getOrDefault(fallback)

fun List<Artist>.json(): String = tree().toString()

fun artists(json: String): List<Artist> = read(json, emptyList()) { it.artists() }

fun Track.json(): String = tree().toString()

fun track(json: String): Track? = read(json, null) { it.jsonObject.track() }

fun List<Item>.items(): String = JsonArray(map { obj("t" to it.track.tree(), "w" to it.why?.tree()) }).toString()

fun items(json: String): List<Item> =
    read(json, emptyList()) { e ->
        e.jsonArray.map { o -> Item(o.jsonObject.getValue("t").jsonObject.track(), o.jsonObject["w"]?.jsonObject?.artist()) }
    }
