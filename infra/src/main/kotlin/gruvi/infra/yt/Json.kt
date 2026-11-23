package gruvi.infra.yt

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal val JsonElement?.obj: JsonObject? get() = this as? JsonObject

internal val JsonElement?.arr: JsonArray? get() = this as? JsonArray

internal val JsonElement?.str: String? get() = (this as? JsonPrimitive)?.contentOrNull

internal operator fun JsonElement?.get(key: String): JsonElement? = obj?.get(key)

internal fun JsonElement?.at(vararg path: String): JsonElement? = path.fold(this) { e, k -> e[k] }

internal fun JsonElement?.find(key: String): JsonElement? {
    when (this) {
        is JsonObject -> {
            this[key]?.let { return it }
            values.forEach { v -> v.find(key)?.let { return it } }
        }
        is JsonArray -> forEach { v -> v.find(key)?.let { return it } }
        else -> {}
    }
    return null
}

internal fun JsonElement?.all(key: String): List<JsonElement> {
    val out = mutableListOf<JsonElement>()

    fun walk(e: JsonElement?) {
        when (e) {
            is JsonObject ->
                e.forEach { (k, v) ->
                    if (k == key) out += v else walk(v)
                }
            is JsonArray -> e.forEach(::walk)
            else -> {}
        }
    }
    walk(this)
    return out
}

internal fun JsonElement?.runs(): List<JsonObject> = this["runs"].arr?.mapNotNull { it.obj }.orEmpty()

internal fun JsonElement?.text(): String? =
    this["simpleText"].str ?: runs().joinToString("") { it["text"].str.orEmpty() }.takeIf { it.isNotEmpty() }
