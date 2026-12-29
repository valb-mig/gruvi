package gruvi.jvm.update

import gruvi.update.Asset
import gruvi.update.Notes
import gruvi.update.Release
import gruvi.update.Releases
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.time.Instant

class Github(
    private val http: HttpClient,
    private val repo: String = "valb-mig/gruvi",
) : Releases {
    override suspend fun all(): List<Release> {
        val r =
            http.get("https://api.github.com/repos/$repo/releases?per_page=30") {
                header("Accept", "application/vnd.github+json")
                header("User-Agent", "gruvi")
            }
        if (!r.status.isSuccess()) return emptyList()
        return Json.parseToJsonElement(r.bodyAsText()).jsonArray.mapNotNull { read(it.jsonObject) }
    }

    private fun read(o: JsonObject): Release? {
        if (o.flag("draft") || o.flag("prerelease")) return null
        val tag = o.text("tag_name") ?: return null
        val at = o.text("published_at")?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() } ?: 0
        val assets =
            o["assets"]?.jsonArray.orEmpty().mapNotNull { e ->
                val a = e.jsonObject
                val name = a.text("name") ?: return@mapNotNull null
                val url = a.text("browser_download_url") ?: return@mapNotNull null
                Asset(name, url, a["size"]?.jsonPrimitive?.longOrNull ?: 0, a.text("digest"))
            }
        return Release(tag, at, o.text("html_url").orEmpty(), assets, Notes.of(o.text("body").orEmpty()))
    }

    private fun JsonObject.text(k: String) = get(k)?.jsonPrimitive?.contentOrNull

    private fun JsonObject.flag(k: String) = get(k)?.jsonPrimitive?.booleanOrNull == true
}
