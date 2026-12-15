package gruvi.infra.discord

import gruvi.jvm.yt.Thumb
import gruvi.track.Track
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.util.UUID
import kotlin.math.abs

data class Activity(
    val track: Track,
    val start: Long,
    val len: Long,
) {
    fun near(o: Activity?): Boolean = o != null && o.track.id == track.id && o.len == len && abs(o.start - start) < SLACK

    fun json(
        label: String,
        pid: Long,
    ): String =
        cmd(pid) {
            putJsonObject("activity") {
                put("type", LISTENING)
                put("details", fit(track.title))
                put("state", fit(track.by))
                putJsonObject("timestamps") {
                    put("start", start)
                    if (len > 0) put("end", start + len)
                }
                putJsonObject("assets") {
                    track.art
                        ?.let { Thumb.at(it.url, COVER) }
                        ?.takeIf { it.length <= LONG }
                        ?.let { put("large_image", it) }
                    track.album?.title?.let { put("large_text", fit(it)) }
                }
                putJsonArray("buttons") {
                    addJsonObject {
                        put("label", label.take(LABEL))
                        put("url", "https://music.youtube.com/watch?v=${track.id.v}")
                    }
                }
            }
        }

    companion object {
        private const val LISTENING = 2
        private const val SLACK = 2_000L
        private const val COVER = 512
        private const val LONG = 256
        private const val TEXT = 128
        private const val LABEL = 32

        fun clear(pid: Long): String = cmd(pid) {}

        private fun cmd(
            pid: Long,
            args: JsonObjectBuilder.() -> Unit,
        ): String =
            buildJsonObject {
                put("cmd", "SET_ACTIVITY")
                put("nonce", UUID.randomUUID().toString())
                putJsonObject("args") {
                    put("pid", pid)
                    args()
                }
            }.toString()

        private fun fit(s: String): String = s.take(TEXT).padEnd(2)
    }
}
