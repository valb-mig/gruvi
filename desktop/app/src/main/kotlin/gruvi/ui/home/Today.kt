package gruvi.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gruvi.event.Ctx.From
import gruvi.mix.Day
import gruvi.mix.Mix
import gruvi.taste.Moment
import gruvi.time.Clock
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.count
import gruvi.ui.kit.Fab
import gruvi.ui.kit.Header
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Sky
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.grain
import gruvi.ui.kit.tap
import gruvi.ui.mix.sub
import gruvi.ui.mix.title
import gruvi.ui.res.R
import gruvi.ui.res.day
import gruvi.ui.res.day_next
import gruvi.ui.res.day_now
import gruvi.ui.res.day_parts
import gruvi.ui.res.songs
import org.jetbrains.compose.resources.stringResource

private val big = RoundedCornerShape(32.dp)
private val small = RoundedCornerShape(24.dp)
private val glass = Color(0x0DFFFCF5)
private val glassEdge = Color(0x24FFFCF5)

private fun light(part: Moment.Part?): Color =
    when (part) {
        Moment.Part.Morning -> Color(0x6BF08A3A)
        Moment.Part.Afternoon -> Color(0x5CF5B238)
        else -> Color(0x6B2F86F2)
    }

private fun Modifier.light(
    part: Moment.Part?,
    x: Float,
    y: Float,
    reach: Float,
): Modifier =
    drawBehind {
        val c = light(part)
        drawRect(Brush.radialGradient(listOf(c, c.copy(alpha = 0f)), Offset(size.width * x, size.height * y), size.width * reach))
    }

private val Mix.part: Moment.Part? get() = Moment.parse(name)?.part

@Composable
fun Today(
    parts: List<Mix>,
    now: Mix?,
    day: Mix?,
) {
    val at = Clock.Sys.now()
    val cur = Day.now(at, Clock.Sys.off(at)).part
    val start = Day.parts.indexOf(cur).coerceAtLeast(0)
    val order = parts.filter { it.part in Day.parts }.sortedBy { (Day.parts.indexOf(it.part) - start).mod(Day.parts.size) }
    val main = order.firstOrNull()
    val rest = order.drop(1)
    Header(stringResource(R.string.day))
    Row(
        Modifier.padding(horizontal = Space.l).fillMaxWidth().height(280.dp),
        horizontalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        main?.let { Big(it, it.part == cur) }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Space.m)) {
            rest.forEach { Side(it) }
            now?.let { Glass(it, sub(it)) }
            day?.let { Glass(it, listOf(count(R.plurals.songs, it.items.size), stringResource(R.string.day_parts)).joinToString(" · ")) }
        }
    }
}

private val huge
    @Composable get() = Kit.t.big.copy(fontSize = 44.sp, lineHeight = 48.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp)

@Composable
private fun RowScope.Big(
    m: Mix,
    live: Boolean,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    Box(
        Modifier
            .weight(1.7f)
            .fillMaxHeight()
            .clip(big)
            .background(Kit.c.bg)
            .light(m.part, 0.8f, 0.62f, 0.55f)
            .grain(32.dp, over = false)
            .tap(press = 0.99f) { nav.go(Key.Mix(m.id)) }
            .padding(Space.xl),
    ) {
        Sky(m.part, Modifier.align(Alignment.TopEnd).width(180.dp))
        Column(Modifier.align(Alignment.BottomStart), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(Kit.c.text))
                T(
                    stringResource(if (live) R.string.day_now else R.string.day_next),
                    style = Kit.t.sub.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                )
            }
            T(title(m), style = huge)
            T(sub(m), style = Kit.t.sub, color = Kit.c.sub)
            Fab(Icons.PlayFill, { g.deck.play(m.tracks, 0, From.Mix) }, Modifier.padding(top = Space.m), size = 48.dp)
        }
    }
}

@Composable
private fun ColumnScope.Side(m: Mix) {
    val nav = LocalNav.current
    Row(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .clip(small)
            .background(Kit.c.bg)
            .light(m.part, 0f, 1.1f, 0.7f)
            .grain(24.dp, over = false)
            .tap(press = 0.99f) { nav.go(Key.Mix(m.id)) }
            .padding(horizontal = Space.l, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Sky(m.part, Modifier.width(52.dp))
        Column(Modifier.weight(1f)) {
            T(title(m), style = Kit.t.strong.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold))
            T(sub(m), style = Kit.t.sub, color = Kit.c.sub)
        }
    }
}

@Composable
private fun Glass(
    m: Mix,
    line: String,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(small)
            .background(glass)
            .border(1.dp, glassEdge, small)
            .tap(press = 0.99f) { nav.go(Key.Mix(m.id)) }
            .padding(horizontal = Space.l, vertical = Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Fab(Icons.PlayFill, { g.deck.play(m.tracks, 0, From.Mix) }, size = 36.dp)
        Column(Modifier.weight(1f)) {
            T(title(m), style = Kit.t.strong.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold))
            T(line, style = Kit.t.sub, color = Kit.c.sub)
        }
    }
}
