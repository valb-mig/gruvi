package gruvi.infra.win

import gruvi.infra.media.Deck
import gruvi.jvm.yt.Thumb
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

class Song(
    private val now: StateFlow<Deck.Now>,
    private val file: File,
) {
    private val pid = ProcessHandle.current().pid()

    fun start(scope: CoroutineScope) {
        file.deleteOnExit()
        scope.launch(Dispatchers.IO) {
            now.map(::json).distinctUntilChanged().collectLatest { s ->
                while (runCatching { put(s) }.isFailure) delay(RETRY)
            }
        }
    }

    private fun put(s: String?) {
        if (s == null) {
            Files.deleteIfExists(file.toPath())
            return
        }
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(s)
        Files.move(tmp.toPath(), file.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
    }

    private fun json(n: Deck.Now): String? {
        val t = n.track ?: return null
        return buildJsonObject {
            put("pid", pid)
            put("state", if (n.playing || n.loading) "playing" else "paused")
            put("title", t.title)
            if (t.artists.isNotEmpty()) put("artist", t.by)
            t.album?.title?.let { put("album", it) }
            t.art?.let { put("cover", Thumb.at(it.url, COVER)) }
            put("url", "https://music.youtube.com/watch?v=${t.id.v}")
            if (n.len > 0) put("ms", n.len)
        }.toString()
    }

    private companion object {
        const val RETRY = 500L
        const val COVER = 544
    }
}
