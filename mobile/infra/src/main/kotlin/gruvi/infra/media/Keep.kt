package gruvi.infra.media

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import gruvi.event.Ctx.From
import gruvi.jvm.codec.json
import gruvi.jvm.codec.track
import gruvi.jvm.kv.Kv
import gruvi.track.Track
import gruvi.util.soft
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put

@UnstableApi
class Keep(
    private val player: Player,
    private val kv: Kv,
    private val wall: () -> Unit,
) : Player.Listener {
    data class Spot(
        val track: Track,
        val from: From,
        val ref: String?,
        val playing: Boolean,
    )

    data class Saved(
        val items: List<MediaItem>,
        val at: Int,
        val ms: Long,
    )

    fun attach() = player.addListener(this)

    override fun onEvents(
        player: Player,
        events: Player.Events,
    ) {
        if (events.contains(Player.EVENT_TIMELINE_CHANGED)) list()
        if (events.containsAny(Player.EVENT_TIMELINE_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_IS_PLAYING_CHANGED)) {
            spot()
            wall()
        }
    }

    private fun list() {
        val n = player.mediaItemCount
        if (n == 0) return
        val q =
            JsonArray(
                (0 until n).mapNotNull { i ->
                    val m = player.getMediaItemAt(i)
                    Items.track(m)?.let { t ->
                        buildJsonObject {
                            put("t", t.json())
                            put("f", Items.from(m).name)
                            Items.ref(m)?.let { put("r", it) }
                        }
                    }
                },
            )
        kv.set(QUEUE, q.toString())
    }

    private fun spot() {
        if (player.mediaItemCount == 0) return
        kv.set(
            SPOT,
            buildJsonObject {
                put("at", player.currentMediaItemIndex)
                put("ms", player.currentPosition)
                put("on", player.isPlaying)
            }.toString(),
        )
    }

    companion object {
        private const val QUEUE = "queue"
        private const val SPOT = "spot"

        fun load(kv: Kv): Saved? =
            soft {
                val q = Json.parseToJsonElement(kv.get(QUEUE) ?: return@soft null).jsonArray
                val s = kv.get(SPOT)?.let { Json.parseToJsonElement(it).jsonObject }
                val items =
                    q.mapNotNull { e ->
                        val o = e.jsonObject
                        val t = track(o["t"]?.jsonPrimitive?.content ?: return@mapNotNull null) ?: return@mapNotNull null
                        val f = runCatching { From.valueOf(o["f"]?.jsonPrimitive?.content.orEmpty()) }.getOrDefault(From.Other)
                        Items.of(t, f, ref = o["r"]?.jsonPrimitive?.content)
                    }
                if (items.isEmpty()) return@soft null
                val at = (s?.get("at")?.jsonPrimitive?.int ?: 0).coerceIn(items.indices)
                Saved(items, at, s?.get("ms")?.jsonPrimitive?.long ?: 0L)
            }

        fun now(kv: Kv): Spot? {
            val s = load(kv) ?: return null
            val m = s.items[s.at]
            val on = soft { kv.get(SPOT)?.let { Json.parseToJsonElement(it).jsonObject["on"]?.jsonPrimitive?.content == "true" } } ?: false
            return Items.track(m)?.let { Spot(it, Items.from(m), Items.ref(m), on) }
        }
    }
}
