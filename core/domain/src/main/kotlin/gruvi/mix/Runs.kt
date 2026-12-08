package gruvi.mix

import gruvi.track.Artist

fun List<Item>.runs(): List<Pair<Artist?, List<IndexedValue<Item>>>> {
    val out = mutableListOf<Pair<Artist?, MutableList<IndexedValue<Item>>>>()
    withIndex().forEach { iv ->
        val last = out.lastOrNull()
        if (last != null && last.first?.name == iv.value.why?.name) last.second += iv else out += iv.value.why to mutableListOf(iv)
    }
    return out
}
