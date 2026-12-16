package gruvi.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import gruvi.ui.kit.Header
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.res.R
import gruvi.ui.res.based
import gruvi.ui.res.based_more
import org.jetbrains.compose.resources.stringResource

private val shape = RoundedCornerShape(Radius.xl)

@Composable
fun Based(
    mixes: List<Mix>,
    lists: List<Playlist>,
) {
    Column {
        Header(stringResource(R.string.based))
        Row(Modifier.padding(horizontal = Space.l), horizontalArrangement = Arrangement.spacedBy(Space.l)) {
            mixes.forEach { m ->
                val art = lists.firstOrNull { it.id.v.toString() == m.ref }?.art ?: m.tracks.covers(1).firstOrNull()
                Spill(m, art, Modifier.weight(1f))
            }
            repeat(3 - mixes.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun Spill(
    m: Mix,
    art: Art?,
    modifier: Modifier,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val faces = m.seeds.faces(m.tracks).take(3)
    Block({ nav.go(Key.Mix(m.id)) }, modifier.aspectRatio(16f / 10f), back = {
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
                    style = Kit.t.big.copy(fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold),
                    lines = 2,
                )
                if (faces.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                        Faces(faces, 24.dp, ring = Kit.c.bg)
                        T(more(m), style = Kit.t.sub, color = Kit.c.sub)
                    }
                }
            }
            Fab(Icons.PlayFill, { g.deck.play(m.tracks, 0, From.Mix) }, size = 36.dp)
        }
    }
}

@Composable
private fun more(m: Mix): String {
    val first = m.seeds.first().name
    return if (m.seeds.size > 1) stringResource(R.string.based_more, first) else first
}
