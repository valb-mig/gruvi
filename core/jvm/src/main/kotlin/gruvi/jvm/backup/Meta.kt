package gruvi.jvm.backup

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

data class Meta(
    val schema: Int,
    val app: String?,
    val from: String,
    val dev: String?,
    val at: Long,
    val events: Long,
    val likes: Long,
    val lists: Long,
    val last: Long?,
) {
    fun json(): String =
        buildJsonObject {
            put("schema", schema)
            put("app", app)
            put("from", from)
            put("dev", dev)
            put("at", at)
            put("events", events)
            put("likes", likes)
            put("lists", lists)
            put("last", last)
        }.toString()

    companion object {
        fun of(s: String): Meta {
            val o = Json.parseToJsonElement(s).jsonObject
            fun long(k: String) = o[k]?.jsonPrimitive?.longOrNull

            fun text(k: String) = o[k]?.jsonPrimitive?.contentOrNull
            return Meta(
                schema = long("schema")?.toInt() ?: error("schema"),
                app = text("app"),
                from = text("from").orEmpty(),
                dev = text("dev"),
                at = long("at") ?: 0,
                events = long("events") ?: 0,
                likes = long("likes") ?: 0,
                lists = long("lists") ?: 0,
                last = long("last"),
            )
        }
    }
}
