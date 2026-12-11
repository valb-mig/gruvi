package gruvi.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import gruvi.track.Artist
import gruvi.ui.LocalGraph
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun photos(list: List<Artist>): List<Artist> {
    val g = LocalGraph.current
    val res by load(list) { list to withContext(Dispatchers.IO) { g.photos.fill(list) } }
    return (res as? Res.Ok)?.v?.takeIf { it.first == list }?.second ?: list
}
