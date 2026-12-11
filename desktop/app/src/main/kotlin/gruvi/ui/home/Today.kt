package gruvi.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import gruvi.ui.kit.Discs
import gruvi.ui.kit.Fab
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Header
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Sky
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.grain
import gruvi.ui.kit.reveal
import gruvi.ui.kit.shown
import gruvi.ui.kit.span
import gruvi.ui.kit.tap
import gruvi.ui.mix.stats
import gruvi.ui.mix.title
import gruvi.ui.res.R
import gruvi.ui.res.day
import gruvi.ui.res.day_date
import gruvi.ui.res.day_parts
import gruvi.ui.res.part_hours
import org.jetbrains.compose.resources.stringResource
import java.time.LocalDate
import java.time.format.TextStyle as Names

private val big = RoundedCornerShape(32.dp)
private val small = RoundedCornerShape(24.dp)

private fun light(part: Moment.Part): Color =
    when (part) {
        Moment.Part.Morning -> Color(0x6BF08A3A)
        Moment.Part.Afternoon -> Color(0x5CF5B238)
        else -> Color(0x6B2F86F2)
    }

private fun Modifier.light(
    part: Moment.Part,
    x: Float,
    y: Float,
    reach: Float,
): Modifier =
    drawBehind {
        val c = light(part)
        drawRect(Brush.radialGradient(listOf(c, c.copy(alpha = 0f)), Offset(size.width * x, size.height * y), size.width * reach))
    }

@Composable
fun Today(
    parts: List<Mix>,
    day: Mix?,
) {
    val at = Clock.Sys.now()
    val cur = Day.now(at, Clock.Sys.off(at)).part
    val by = parts.associateBy { Moment.parse(it.name)?.part }
    val from = Day.parts.indexOf(cur).coerceAtLeast(0)
    val list = (Day.parts.drop(from) + Day.parts.take(from)).mapNotNull { p -> by[p]?.let { p to it } }
    Header(stringResource(R.string.day), aside = date(LocalDate.now()))
    Column(Modifier.padding(horizontal = Space.l), verticalArrangement = Arrangement.spacedBy(Space.m)) {
        list.firstOrNull()?.let { (p, m) ->
            Row(Modifier.fillMaxWidth().height(336.dp), horizontalArrangement = Arrangement.spacedBy(Space.l)) {
                Big(p, m)
                if (list.size > 1) {
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Space.m)) {
                        list.drop(1).forEach { (p, m) -> Side(p, m) }
                    }
                }
            }
        }
        day?.let { Whole(it) }
    }
}

internal val huge
    @Composable get() = Kit.t.big.copy(fontSize = 44.sp, lineHeight = 48.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp)

@Composable
private fun date(d: LocalDate): String =
    stringResource(
        R.string.day_date,
        d.dayOfWeek.getDisplayName(Names.FULL, br).substringBefore('-'),
        "${d.dayOfMonth}",
        d.month.getDisplayName(Names.FULL, br),
    )

@Composable
private fun Facts(
    p: Moment.Part,
    m: Mix,
    style: TextStyle,
    glyph: Dp,
) {
    val (from, to) = Day.span(p)
    val line = listOf(stringResource(R.string.part_hours, "$from", "$to"), stats(m))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Glyph(Icons.Clock, size = glyph, tint = Kit.c.sub)
        T(line.joinToString(" · "), style = style, color = Kit.c.sub)
    }
}

@Composable
private fun RowScope.Big(
    p: Moment.Part,
    m: Mix,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    Box(
        Modifier
            .weight(1.7f)
            .fillMaxHeight()
            .clip(big)
            .background(Kit.c.bg)
            .light(p, 0.8f, 0.62f, 0.55f)
            .grain(32.dp, over = false)
            .tap(press = 0.99f, shape = big) { nav.go(Key.Mix(m.id)) }
            .padding(Space.xl),
    ) {
        Sky(p, Modifier.align(Alignment.TopEnd).width(180.dp))
        Column(Modifier.align(Alignment.BottomStart), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            T(title(m), style = huge)
            Facts(p, m, Kit.t.body.copy(fontSize = 15.sp), 15.dp)
            Discs(m.tracks.covers(3), 128.dp, Modifier.padding(top = Space.l), stack = true)
        }
        Fab(Icons.PlayFill, { g.deck.play(m.tracks, 0, From.Mix) }, Modifier.align(Alignment.BottomEnd), size = 48.dp)
    }
}

@Composable
private fun ColumnScope.Side(
    p: Moment.Part,
    m: Mix,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val src = remember { MutableInteractionSource() }
    val shown = src.shown()
    Box(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .clip(small)
            .background(Kit.c.bg)
            .light(p, 0f, 1.1f, 0.7f)
            .grain(24.dp, over = false)
            .hoverable(src)
            .tap(press = 0.99f, shape = small) { nav.go(Key.Mix(m.id)) }
            .padding(Space.l),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            Sky(p, Modifier.width(52.dp))
            Column {
                T(title(m), style = Kit.t.strong.copy(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold))
                Facts(p, m, Kit.t.sub, 13.dp)
            }
        }
        Discs(m.tracks.covers(3), 56.dp, Modifier.align(Alignment.BottomStart))
        Fab(
            Icons.PlayFill,
            { g.deck.play(m.tracks, 0, From.Mix) },
            Modifier.align(Alignment.BottomEnd).reveal(shown),
            size = 36.dp,
        )
    }
}

@Composable
private fun Whole(m: Mix) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(small)
            .tap(press = 0.99f, lit = false) { nav.go(Key.Mix(m.id)) }
            .padding(horizontal = Space.l, vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Fab(Icons.PlayFill, { g.deck.play(m.tracks, 0, From.Mix) }, size = 36.dp)
        Column(Modifier.weight(1f)) {
            T(title(m), style = Kit.t.strong.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold))
            val line = listOf(stats(m), stringResource(R.string.day_parts))
            T(line.joinToString(" · "), style = Kit.t.sub, color = Kit.c.sub)
        }
        Discs(m.tracks.covers(5), 36.dp)
    }
}
