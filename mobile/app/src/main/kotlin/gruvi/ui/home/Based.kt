package gruvi.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.event.Ctx.From
import gruvi.lib.Playlist
import gruvi.mix.Mix
import gruvi.track.Art
import gruvi.track.covers
import gruvi.track.faces
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.kit.Bleed
import gruvi.ui.kit.Block
import gruvi.ui.kit.Edge
import gruvi.ui.kit.Fab
import gruvi.ui.kit.Faces
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Shelf
import gruvi.ui.kit.Space
import gruvi.ui.kit.T

private val shape = RoundedCornerShape(Radius.xl)

@UnstableApi
@Composable
fun Based(
    mixes: List<Mix>,
    lists: List<Playlist>,
) {
    Shelf(stringResource(R.string.based), null, Icons.Library) {
        items(mixes, key = { it.id }) { m ->
            Spill(m, lists.firstOrNull { it.id.v.toString() == m.ref }?.art ?: m.tracks.covers(1).firstOrNull())
        }
    }
}

@UnstableApi
@Composable
private fun Spill(
    m: Mix,
    art: Art?,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val faces = m.seeds.faces(m.tracks).take(3)
    Block({ nav.go(Key.Mix(m.id)) }, Modifier.size(280.dp, 175.dp), back = {
        Box(Modifier.matchParentSize().background(Kit.c.bg))
        Bleed(art, Kit.c.bg, Modifier.matchParentSize(), part = 0.64f)
        Edge(Kit.c.line, shape)
    }) {
        Row(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(Space.l),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                T(
                    m.name.orEmpty(),
                    style = Kit.t.big.copy(fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold),
                    lines = 2,
                )
                if (faces.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                        Faces(faces, 22.dp, ring = Kit.c.bg)
                        T(more(m), style = Kit.t.sub, color = Kit.c.sub)
                    }
                }
            }
            Fab(Icons.Play, { g.deck.play(m.tracks, 0, From.Mix) }, size = 36.dp)
        }
    }
}

@Composable
private fun more(m: Mix): String {
    val first = m.seeds.first().name
    return if (m.seeds.size > 1) stringResource(R.string.based_more, first) else first
}
