package gruvi.app

import gruvi.event.Ctx.From
import gruvi.infra.media.Deck
import gruvi.jvm.codec.json
import gruvi.jvm.codec.track
import gruvi.jvm.kv.Kv
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class Keep(
    private val deck: Deck,
    private val kv: Kv,
    private val scope: CoroutineScope,
) {
    fun load() {
        val cues =
            runCatching {
                Json.parseToJsonElement(kv.get(QUEUE) ?: return).jsonArray.mapNotNull { e ->
                    val o = e.jsonObject
                    val t = track(o["t"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null) ?: return@mapNotNull null
                    val f = runCatching { From.valueOf(o["f"]?.jsonPrimitive?.contentOrNull.orEmpty()) }.getOrDefault(From.Other)
                    Deck.Cue(t, f, o["r"]?.jsonPrimitive?.contentOrNull)
                }
            }.getOrNull().orEmpty()
        val at = kv.get(AT)?.toIntOrNull() ?: 0
        val ms = kv.get(POS)?.toLongOrNull() ?: 0
        if (cues.isNotEmpty()) deck.restore(cues, at.coerceIn(cues.indices), ms)
        watch()
    }

    @OptIn(kotlinx.coroutines.FlowPreview::class)
    private fun watch() {
        scope.launch {
            deck.queue.debounce(1_000).collect { save() }
        }
        scope.launch {
            deck.now
                .map { it.at }
                .distinctUntilChanged()
                .drop(1)
                .collect { save() }
        }
        scope.launch {
            while (isActive) {
                delay(10_000)
                if (deck.now.value.track != null) kv.set(POS, deck.pos().toString())
            }
        }
    }

    fun save() {
        val cues = deck.cues()
        val at = deck.now.value.at
        val from = window(cues.size, at, MAX)
        val all = cues.drop(from).take(MAX)
        val arr =
            JsonArray(
                all.map { c ->
                    JsonObject(
                        buildMap {
                            put("t", JsonPrimitive(c.track.json()))
                            put("f", JsonPrimitive(c.from.name))
                            c.ref?.let { put("r", JsonPrimitive(it)) }
                        },
                    )
                },
            )
        kv.set(QUEUE, arr.toString())
        kv.set(AT, (at - from).coerceAtLeast(0).toString())
        kv.set(POS, deck.pos().toString())
    }

    private companion object {
        const val QUEUE = "keep.queue"
        const val AT = "keep.at"
        const val POS = "keep.pos"
        const val MAX = 500
    }
}

internal fun window(
    size: Int,
    at: Int,
    max: Int,
): Int = minOf((size - max).coerceAtLeast(0), at.coerceAtLeast(0))
