package gruvi.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import gruvi.event.Ctx.From
import gruvi.mix.Mix
import gruvi.track.Track
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.kit.Faces
import gruvi.ui.kit.Pill
import gruvi.ui.kit.Space
import gruvi.ui.res.R
import gruvi.ui.res.now_title
import gruvi.ui.res.resume
import org.jetbrains.compose.resources.stringResource

@Composable
fun Resume(
    m: Mix,
    recent: List<Track>,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val seen = recent + m.tracks
    val faces = m.seeds.mapNotNull { a -> a.art ?: seen.firstOrNull { t -> t.artists.any { it.id == a.id } }?.art }.distinct().take(3)
    val name = m.seeds.firstOrNull()?.let { stringResource(R.string.resume, it.name) } ?: stringResource(R.string.now_title)
    Box(Modifier.fillMaxWidth().padding(top = Space.m), contentAlignment = Alignment.TopCenter) {
        Pill({ nav.go(Key.Mix(m.id)) }, { g.deck.play(m.tracks, 0, From.Mix) }, name) {
            if (faces.isNotEmpty()) Faces(faces)
        }
    }
}
