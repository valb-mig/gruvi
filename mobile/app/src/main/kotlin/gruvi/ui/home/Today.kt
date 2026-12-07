package gruvi.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.count
import gruvi.ui.kit.Fab
import gruvi.ui.kit.Header
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Sky
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.grain
import gruvi.ui.kit.light
import gruvi.ui.kit.tap
import gruvi.ui.mix.sub
import gruvi.ui.mix.title

@UnstableApi
@Composable
fun Today(
    now: Mix?,
    day: Mix?,
    parts: List<Mix>,
) {
    val cur = remember(parts) { System.currentTimeMillis().let { Day.now(it, Clock.Sys.off(it)).part } }
    val by = parts.associateBy { Moment.parse(it.name)?.part }
    val from = Day.parts.indexOf(cur).coerceAtLeast(0)
    val list = (Day.parts.drop(from) + Day.parts.take(from)).mapNotNull { p -> by[p]?.let { p to it } }
    Column {
        Header(stringResource(R.string.today), icon = Icons.Pulse)
        Column(
            Modifier.fillMaxWidth().padding(horizontal = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            list.firstOrNull()?.let { (p, m) -> Big(p, m, p == cur) }
            list.drop(1).forEach { (p, m) -> Small(p, m) }
            now?.let { Glass(it, sub(it)) }
            day?.let { Glass(it, stringResource(R.string.day_sub, count(R.plurals.songs, it.items.size))) }
        }
    }
}

@Composable
private fun Lamp(
    color: Color,
    x: Float,
    y: Float,
    reach: Float,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.clip(RoundedCornerShape(Radius.xl)).background(Kit.c.bg)) {
        Box(
            Modifier
                .matchParentSize()
                .drawWithCache {
                    val b = Brush.radialGradient(
                        listOf(color, Color.Transparent), Offset(size.width * x, size.height * y),
                        size.width * reach,
                    )
                    onDrawBehind { drawRect(b) }
                }.grain(),
        )
        content()
    }
}

@UnstableApi
@Composable
private fun Big(
    p: Moment.Part,
    m: Mix,
    live: Boolean,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    Lamp(light(p), 0.8f, 0.62f, 0.4f, Modifier.fillMaxWidth().height(220.dp).tap(press = 0.98f) { nav.go(Key.Mix(m.id)) }) {
        Sky(p, Modifier.align(Alignment.TopEnd).padding(Space.l).width(140.dp))
        Column(Modifier.align(Alignment.BottomStart).padding(Space.l)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(Kit.c.text))
                Spacer(Modifier.width(6.dp))
                val label = if (live) R.string.now_label else R.string.next_label
                T(stringResource(label), style = Kit.t.sub.copy(fontWeight = FontWeight.SemiBold))
            }
            T(title(m), style = Kit.t.big.copy(fontSize = 34.sp, lineHeight = 40.sp))
            T(sub(m), style = Kit.t.sub, color = Kit.c.sub)
            Spacer(Modifier.height(Space.m))
            Fab(Icons.Play, { g.deck.play(m.tracks, 0, From.Mix) }, size = 48.dp)
        }
    }
}

@Composable
private fun Small(
    p: Moment.Part,
    m: Mix,
) {
    val nav = LocalNav.current
    Lamp(light(p), 0f, 1.1f, 0.5f, Modifier.fillMaxWidth().tap(press = 0.98f) { nav.go(Key.Mix(m.id)) }) {
        Row(Modifier.padding(horizontal = Space.l, vertical = Space.m), verticalAlignment = Alignment.CenterVertically) {
            Sky(p, Modifier.width(52.dp))
            Spacer(Modifier.width(Space.m))
            Column(Modifier.weight(1f)) {
                T(title(m), style = Kit.t.head.copy(fontWeight = FontWeight.Bold))
                T(sub(m), style = Kit.t.sub, color = Kit.c.sub)
            }
        }
    }
}

@UnstableApi
@Composable
private fun Glass(
    m: Mix,
    line: String,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val shape = RoundedCornerShape(Radius.xl)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
            .tap(press = 0.98f) { nav.go(Key.Mix(m.id)) }
            .padding(horizontal = Space.l, vertical = Space.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Fab(Icons.Play, { g.deck.play(m.tracks, 0, From.Mix) }, size = 36.dp)
        Spacer(Modifier.width(Space.m))
        Column(Modifier.weight(1f)) {
            T(title(m), style = Kit.t.head.copy(fontWeight = FontWeight.Bold))
            T(line, style = Kit.t.sub, color = Kit.c.sub)
        }
    }
}
