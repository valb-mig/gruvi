package gruvi.jvm.codec

import gruvi.share.Guest
import gruvi.share.Pack
import gruvi.track.Artist
import gruvi.track.Track
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlin.math.roundToInt

private const val LINK = "gruvi://share/"
private const val V = 1
private const val SONGS = "songs"
private const val TASTE = "taste"

private fun List<Track>.tree(full: Boolean) = JsonArray(map { if (full) it.tree() else JsonPrimitive(it.id.v) })

private fun JsonElement.tracks() =
    jsonArray.mapNotNull { e ->
        (e as? JsonObject)?.track() ?: e.jsonPrimitive.contentOrNull?.let { Track(Track.Id(it), "", emptyList()) }
    }

private fun Pair<Artist, Double>.tree(full: Boolean) =
    obj(
        "i" to first.id?.let { JsonPrimitive(it.v) },
        "n" to JsonPrimitive(first.name),
        "art" to first.art?.takeIf { full }?.let { JsonPrimitive(it.url) },
        "w" to JsonPrimitive((second * 100).roundToInt() / 100.0),
    )

private fun JsonObject.weighed() = artist() to (this["w"]?.jsonPrimitive?.doubleOrNull ?: 0.0)

internal fun Guest.tree(full: Boolean = true) =
    obj(
        "v" to JsonPrimitive(V),
        "k" to JsonPrimitive(TASTE),
        "n" to JsonPrimitive(name),
        "at" to JsonPrimitive(at),
        "a" to JsonArray(artists.map { it.tree(full) }),
        "t" to songs.tree(full),
    )

internal fun JsonObject.guest() =
    Guest(
        name = s("n").orEmpty(),
        artists = this["a"]?.jsonArray?.map { it.jsonObject.weighed() }.orEmpty(),
        songs = this["t"]?.tracks().orEmpty(),
        at = this["at"]?.jsonPrimitive?.longOrNull ?: 0,
    )

private fun Pack.tree(full: Boolean): JsonObject =
    when (this) {
        is Pack.Songs -> obj("v" to JsonPrimitive(V), "k" to JsonPrimitive(SONGS), "n" to JsonPrimitive(name), "t" to tracks.tree(full))
        is Pack.Taste -> guest.tree(full)
    }

private fun JsonObject.pack(): Pack? =
    when (s("k")) {
        SONGS -> Pack.Songs(s("n").orEmpty(), this["t"]?.tracks().orEmpty())
        TASTE -> Pack.Taste(guest())
        else -> null
    }?.takeIf { it.valid }

private val Pack.valid: Boolean
    get() =
        when (this) {
            is Pack.Songs -> tracks.isNotEmpty()
            is Pack.Taste -> guest.name.isNotBlank() && (guest.artists.isNotEmpty() || guest.songs.isNotEmpty())
        }

private fun zip(s: String): String {
    val d = Deflater(Deflater.BEST_COMPRESSION, true).apply {
        setInput(s.toByteArray())
        finish()
    }
    val out = ByteArrayOutputStream()
    val buf = ByteArray(4096)
    while (!d.finished()) out.write(buf, 0, d.deflate(buf))
    d.end()
    return Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray())
}

private fun unzip(s: String): String {
    val i = Inflater(true).apply { setInput(Base64.getUrlDecoder().decode(s)) }
    val out = ByteArrayOutputStream()
    val buf = ByteArray(4096)
    while (!i.finished()) {
        val n = i.inflate(buf)
        if (n == 0 && (i.needsInput() || i.needsDictionary())) break
        out.write(buf, 0, n)
    }
    i.end()
    return out.toString(Charsets.UTF_8)
}

fun Pack.json(): String = tree(true).toString()

fun Pack.link(): String = LINK + zip(tree(false).toString())

fun pack(text: String): Pack? {
    val s = text.trim()
    val json = if (s.startsWith(LINK)) runCatching { unzip(s.removePrefix(LINK).substringBefore('?')) }.getOrNull() else s
    return json?.let { j -> read(j, null) { it.jsonObject.pack() } }
}
