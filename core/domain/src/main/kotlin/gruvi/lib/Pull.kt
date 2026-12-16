package gruvi.lib

import gruvi.track.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class Pull {
    private val now = MutableStateFlow<Saves.Run?>(null)
    val run: StateFlow<Saves.Run?> = now.asStateFlow()

    @Volatile
    private var cut: Track.Id? = null

    fun start(id: Track.Id) {
        cut = null
        now.value = Saves.Run(id, 0, null)
    }

    fun step(
        got: Long,
        size: Long?,
    ): Boolean {
        val r = now.value ?: return true
        if (size != r.size || mark(got, size) != mark(r.got, r.size)) now.value = r.copy(got = got, size = size)
        return cut != r.id
    }

    fun end() {
        now.value = null
    }

    fun abort(ids: Collection<Track.Id>) {
        now.value?.id?.takeIf { it in ids }?.let { cut = it }
    }

    private fun mark(
        got: Long,
        size: Long?,
    ) = if (size != null && size > 0) got * 100 / size else got shr 20
}
