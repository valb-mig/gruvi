package gruvi.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import gruvi.event.Ctx.From
import gruvi.mix.Hint
import gruvi.track.Track
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.TrackMenu
import gruvi.ui.kit.Cover
import gruvi.ui.kit.Ghost
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Header
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Line
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Space
import gruvi.ui.kit.reveal
import gruvi.ui.kit.shade
import gruvi.ui.kit.shown
import gruvi.ui.mix.Less
import gruvi.ui.mix.because
import gruvi.ui.res.R
import gruvi.ui.res.hints
import gruvi.ui.res.recent
import org.jetbrains.compose.resources.stringResource

private const val HINTS = 5
private const val PLAYED = 10
private val scrim = Color(0x8C000000)

@Composable
fun Side(
    hints: List<Hint>,
    recent: List<Track>,
    modifier: Modifier = Modifier,
) {
    val nav = LocalNav.current
    val line = Kit.c.line
    Column(
        modifier
            .drawBehind { drawRect(line, size = Size(1.dp.toPx(), size.height)) }
            .verticalScroll(rememberScrollState())
            .padding(start = Space.s, top = Space.l, bottom = Space.l),
    ) {
        if (hints.isNotEmpty()) {
            Header(stringResource(R.string.hints), onMore = { nav.go(Key.Taste) })
            hints.take(HINTS).forEach { Pick(it) }
            Spacer(Modifier.height(Space.xl))
        }
        if (recent.isNotEmpty()) {
            Header(stringResource(R.string.recent), onMore = { nav.go(Key.Recent) })
            val list = recent.take(PLAYED)
            list.forEachIndexed { i, _ -> Played(list, i) }
        }
    }
}

@Composable
private fun Pick(h: Hint) {
    val nav = LocalNav.current
    val sheets = LocalSheets.current
    val a = h.artist
    val src = remember { MutableInteractionSource() }
    val shown = src.shown()
    val less = { sheets.open { Less(a) } }
    Line(
        a.name,
        because(h),
        { nav.go(Key.Artist(a.id!!.v, a.name)) },
        Modifier.hoverable(src).shade(shown),
        art = a.art,
        circle = true,
        trail = { Ghost(Icons.Close, less, Modifier.reveal(shown), glyph = 16.dp) },
        long = less,
    )
}

@Composable
private fun Played(
    list: List<Track>,
    i: Int,
) {
    val g = LocalGraph.current
    val sheets = LocalSheets.current
    val t = list[i]
    val src = remember { MutableInteractionSource() }
    val shown = src.shown()
    Line(
        t.title,
        t.by,
        { g.deck.play(list, i, From.Recent) },
        Modifier.hoverable(src).shade(shown),
        lead = {
            Box(Modifier.size(48.dp)) {
                Cover(t.art, 48.dp)
                Box(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = shown.value }
                        .clip(RoundedCornerShape(Radius.s))
                        .background(scrim),
                    contentAlignment = Alignment.Center,
                ) {
                    Glyph(Icons.PlayFill, size = 18.dp)
                }
            }
        },
        long = { sheets.open { TrackMenu(t, From.Recent) } },
    )
}
