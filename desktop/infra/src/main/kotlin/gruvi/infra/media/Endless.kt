package gruvi.infra.media

import gruvi.catalog.Catalog
import gruvi.event.Ctx.From
import gruvi.jvm.media.Line
import gruvi.track.Track
import gruvi.util.soft
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class Endless(
    private val deck: Deck,
    private val catalog: Catalog,
    private val line: Line,
    private val scope: CoroutineScope,
) : Deck.Ear {
    private var seed: String? = null

    override fun moved(
        c: Deck.Cue?,
        why: Deck.Why,
    ) = check()

    override fun changed() = check()

    private fun check() {
        val all = deck.cues()
        val n = all.size
        val at = deck.index()
        if (n == 0 || n - at > LEFT) return
        val id =
            deck
                .cur()
                ?.track
                ?.id
                ?.v ?: return
        if (id == seed) return
        seed = id
        scope.launch {
            val have = all.map { it.track.id.v }.toSet()
            val more =
                soft { catalog.radio(Track.Id(id)) }
                    .orEmpty()
                    .filter { it.id.v !in have }
                    .take(MORE)
            more.forEach(line::know)
            if (more.isNotEmpty()) deck.add(more.map { Deck.Cue(it, From.Radio) })
        }
    }

    private companion object {
        const val LEFT = 2
        const val MORE = 25
    }
}
