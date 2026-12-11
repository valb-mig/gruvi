package gruvi.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.event.Ctx.From
import gruvi.mix.Day
import gruvi.mix.Mix
import gruvi.taste.Moment
import gruvi.time.Clock
import gruvi.track.covers
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.br
import gruvi.ui.kit.Block
import gruvi.ui.kit.Discs
import gruvi.ui.kit.Fab
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Header
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Sky
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.grain
import gruvi.ui.kit.light
import gruvi.ui.kit.span
import gruvi.ui.kit.tap
import gruvi.ui.mix.stats
import gruvi.ui.mix.title
import java.time.LocalDate
import java.time.format.TextStyle

@UnstableApi
@Composable
fun Today(
    day: Mix?,
    parts: List<Mix>,
) {
    val cur = remember(parts) { System.currentTimeMillis().let { Day.now(it, Clock.Sys.off(it)).part } }
    val by = parts.associateBy { Moment.parse(it.name)?.part }
    val from = Day.parts.indexOf(cur).coerceAtLeast(0)
    val list = (Day.parts.drop(from) + Day.parts.take(from)).mapNotNull { p -> by[p]?.let { p to it } }
    Column {
        Header(stringResource(R.string.today), aside = date(LocalDate.now()))
        Column(
            Modifier.fillMaxWidth().padding(horizontal = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            list.firstOrNull()?.let { (p, m) -> Big(p, m) }
            if (list.size > 1) {
                Row(Modifier.fillMaxWidth().height(144.dp), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                    list.drop(1).forEach { (p, m) -> Small(p, m, Modifier.weight(1f).fillMaxHeight()) }
                }
            }
            day?.let { Whole(it) }
        }
    }
}

internal val huge
    @Composable get() = Kit.t.big.copy(fontSize = 34.sp, lineHeight = 40.sp)

@Composable
private fun date(d: LocalDate): String =
    stringResource(
        R.string.day_date,
        d.dayOfWeek.getDisplayName(TextStyle.FULL, br).substringBefore('-'),
        "${d.dayOfMonth}",
        d.month.getDisplayName(TextStyle.FULL, br),
    )

@Composable
private fun Facts(
    p: Moment.Part,
    m: Mix,
    split: Boolean = false,
) {
    val (from, to) = Day.span(p)
    val hours = stringResource(R.string.part_hours, "$from", "$to")
    val rest = stats(m)
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Glyph(Icons.Clock, size = 13.dp, tint = Kit.c.sub)
            Spacer(Modifier.width(6.dp))
            T(if (split) hours else "$hours · $rest", style = Kit.t.sub, color = Kit.c.sub)
        }
        if (split) T(rest, style = Kit.t.sub, color = Kit.c.sub)
    }
}

@Composable
private fun BoxScope.Lamp(
    color: Color,
    x: Float,
    y: Float,
    reach: Float,
) = Box(
    Modifier
        .matchParentSize()
        .background(Kit.c.bg)
        .drawWithCache {
            val b = Brush.radialGradient(
                listOf(color, Color.Transparent), Offset(size.width * x, size.height * y),
                size.width * reach,
            )
            onDrawBehind { drawRect(b) }
        }.grain(),
)

@UnstableApi
@Composable
private fun Big(
    p: Moment.Part,
    m: Mix,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    Block({ nav.go(Key.Mix(m.id)) }, Modifier.fillMaxWidth().height(252.dp), back = { Lamp(light(p), 0.8f, 0.62f, 0.4f) }) {
        Sky(p, Modifier.align(Alignment.TopEnd).padding(Space.l).width(128.dp))
        Column(Modifier.align(Alignment.BottomStart).padding(Space.l)) {
            T(title(m), style = huge)
            Facts(p, m)
            Spacer(Modifier.height(Space.m))
            Discs(m.tracks.covers(3), 84.dp, stack = true)
        }
        Fab(Icons.Play, { g.deck.play(m.tracks, 0, From.Mix) }, Modifier.align(Alignment.BottomEnd).padding(Space.l), size = 48.dp)
    }
}

@Composable
private fun Small(
    p: Moment.Part,
    m: Mix,
    modifier: Modifier,
) {
    val nav = LocalNav.current
    Block({ nav.go(Key.Mix(m.id)) }, modifier, back = { Lamp(light(p), 0f, 1.1f, 0.5f) }) {
        Sky(p, Modifier.align(Alignment.TopEnd).padding(Space.m).width(36.dp))
        Column(Modifier.fillMaxHeight().padding(Space.m), verticalArrangement = Arrangement.SpaceBetween) {
            Column {
                T(title(m), style = Kit.t.head.copy(fontWeight = FontWeight.Bold))
                Facts(p, m, split = true)
            }
            Discs(m.tracks.covers(3), 42.dp)
        }
    }
}

@UnstableApi
@Composable
private fun Whole(m: Mix) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.xl))
            .tap(press = 0.99f) { nav.go(Key.Mix(m.id)) }
            .padding(horizontal = Space.l, vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Fab(Icons.Play, { g.deck.play(m.tracks, 0, From.Mix) }, size = 36.dp)
        Spacer(Modifier.width(Space.m))
        Column(Modifier.weight(1f)) {
            T(title(m), style = Kit.t.head.copy(fontWeight = FontWeight.Bold))
            T(stringResource(R.string.day_sub, stats(m)), style = Kit.t.sub, color = Kit.c.sub)
        }
    }
}
