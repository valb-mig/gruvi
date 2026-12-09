package gruvi.ui.moods

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gruvi.event.Ctx.From
import gruvi.moods.Phase
import gruvi.moods.Recap
import gruvi.track.Art
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.LocalShell
import gruvi.ui.common.Hero
import gruvi.ui.common.Oops
import gruvi.ui.common.Res
import gruvi.ui.common.Top
import gruvi.ui.common.TrackLine
import gruvi.ui.common.current
import gruvi.ui.common.kept
import gruvi.ui.common.load
import gruvi.ui.kit.Action
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Cover
import gruvi.ui.kit.Dot
import gruvi.ui.kit.Ease
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Header
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Mosaic
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Shelf
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.span
import gruvi.ui.kit.tap
import gruvi.ui.kit.tint
import gruvi.ui.mix.names
import gruvi.ui.res.R
import gruvi.ui.res.back_in_time
import gruvi.ui.res.live
import gruvi.ui.res.moods
import gruvi.ui.res.moods_empty
import gruvi.ui.res.moods_empty_sub
import gruvi.ui.res.moods_sub
import gruvi.ui.res.phase_songs
import gruvi.ui.res.send
import gruvi.ui.res.your_month
import gruvi.ui.res.your_phases
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

@Composable
fun Moods() {
    val g = LocalGraph.current
    var retry by remember { mutableIntStateOf(0) }
    val res by load(retry) { withContext(Dispatchers.Default) { g.moods.recaps(12) } to g.moods.phases() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
        item { Top() }
        item { Hero(stringResource(R.string.moods), stringResource(R.string.moods_sub)) }
        when (val r = res) {
            Res.Wait -> item { Busy() }
            is Res.Err -> item { Oops(r.e) { retry++ } }
            is Res.Ok -> {
                val (months, phases) = r.v
                if (months.isEmpty() && phases.isEmpty()) {
                    item { Empty(Icons.Hourglass, stringResource(R.string.moods_empty), stringResource(R.string.moods_empty_sub)) }
                }
                if (months.isNotEmpty()) item { Months(months) }
                if (phases.isNotEmpty()) item { Header(stringResource(R.string.your_phases), null, Icons.Hourglass) }
                itemsIndexed(phases, key = { _, p -> p.from.toString() }) { i, p -> Stop(p, i == 0, i == phases.lastIndex) }
            }
        }
    }
}

@Composable
fun Months(
    recaps: List<Recap>,
    onMore: (() -> Unit)? = null,
) {
    Shelf(stringResource(R.string.your_month), onMore = onMore) {
        items(recaps, key = { "${it.year}-${it.month}" }) { Month(it) }
    }
}

@Composable
private fun Month(r: Recap) {
    val nav = LocalNav.current
    val arts = r.songs.take(3).map { it.first.art }
    val t = tint(arts.firstOrNull())
    val deep = t?.let { Color(it.deep) } ?: Kit.c.raised
    val top = t?.let { lerp(deep, Color(it.tone), 0.22f) } ?: Kit.c.raised
    val hover = remember { MutableInteractionSource() }
    val on by hover.collectIsHoveredAsState()
    val open = animateFloatAsState(if (on) 1f else 0f, tween(500, easing = Ease), label = "fan")
    val dim = Kit.c.text.copy(alpha = 0.65f)
    Box(
        Modifier
            .size(212.dp, 272.dp)
            .clip(RoundedCornerShape(Radius.xl))
            .background(Brush.verticalGradient(0f to top, 0.7f to deep))
            .hoverable(hover)
            .tap(press = 0.98f) { nav.go(Key.Recap(r.year, r.month)) }
            .padding(Space.l),
    ) {
        Column(Modifier.align(Alignment.TopStart)) {
            T(month(r.month), style = Kit.t.big.copy(fontSize = 26.sp, lineHeight = 28.sp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                T("${r.year}", style = Kit.t.sub, color = dim)
                if (r.live) {
                    Dot(Kit.c.text, 6)
                    T(stringResource(R.string.live), style = Kit.t.tiny)
                }
            }
        }
        Fan(arts, open, Modifier.align(Alignment.Center).offset(y = Space.s))
        Column(Modifier.align(Alignment.BottomStart)) {
            r.artists.firstOrNull()?.let { T(it.first.name, style = Kit.t.strong.copy(fontSize = 13.sp)) }
            T(span(r.ms), style = Kit.t.tiny, color = dim)
        }
    }
}

@Composable
private fun Fan(
    arts: List<Art?>,
    open: State<Float>,
    modifier: Modifier,
) {
    val shape = RoundedCornerShape(Radius.m)
    Box(modifier.size(180.dp, 100.dp), contentAlignment = Alignment.Center) {
        listOf(1 to -1f, 2 to 1f, 0 to 0f).forEach { (i, side) ->
            if (i < arts.size) {
                Cover(
                    arts[i],
                    88.dp,
                    Modifier
                        .graphicsLayer {
                            val f = open.value
                            val s = if (side == 0f) 1f else 0.86f
                            scaleX = s
                            scaleY = s
                            translationX = side * (34f + 10f * f).dp.toPx()
                            translationY = if (side == 0f) -(4f + 2f * f).dp.toPx() else 0f
                            rotationZ = side * (10f + 2f * f)
                        }.shadow(8.dp, shape),
                    round = Radius.m,
                )
            }
        }
    }
}

@Composable
private fun Stop(
    p: Phase,
    first: Boolean,
    last: Boolean,
) {
    val nav = LocalNav.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(112.dp)
            .tap(press = 0.98f) { nav.go(Key.Phase(p.from.toString())) }
            .padding(horizontal = Space.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(24.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
            Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.width(2.dp).weight(1f).background(if (first) Kit.c.bg else Kit.c.line))
                Box(Modifier.size(12.dp).clip(CircleShape).background(if (first) Kit.c.text else Kit.c.sub))
                Box(Modifier.width(2.dp).weight(1f).background(if (last) Kit.c.bg else Kit.c.line))
            }
        }
        Spacer(Modifier.width(Space.m))
        Mosaic(p.songs.map { it.art }, 80.dp)
        Spacer(Modifier.width(Space.m))
        Column(Modifier.weight(1f)) {
            T(period(p), style = Kit.t.tiny, color = Kit.c.sub)
            T(p.genre?.replaceFirstChar { it.uppercase() } ?: names(p.artists.map { it.name }), style = Kit.t.head, lines = 2)
            T(mins(p.ms), style = Kit.t.sub, color = Kit.c.sub)
        }
    }
}

@Composable
fun PhasePage(k: Key.Phase) {
    val g = LocalGraph.current
    val scope = rememberCoroutineScope()
    val shell = LocalShell.current
    val layer = rememberGraphicsLayer()
    val on = current()
    val res by load(k.from) { g.moods.phases().firstOrNull { it.from.toString() == k.from } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
        item { Top() }
        val p = (res as? Res.Ok)?.v
        if (p == null) {
            item { Busy() }
            return@LazyColumn
        }
        item {
            Column(Modifier.padding(horizontal = 56.dp, vertical = Space.s)) { PhaseCard(p, layer) }
        }
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(Space.l),
                horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.CenterHorizontally),
            ) {
                Action(stringResource(R.string.back_in_time), { g.deck.play(p.songs, 0, From.Mix) }, icon = Icons.PlayFill, main = true)
                Action(stringResource(R.string.send), { scope.launch { kept(shell, send(layer, "fase-${p.from}")) } }, icon = Icons.Share)
            }
        }
        item { Header(stringResource(R.string.phase_songs)) }
        itemsIndexed(p.songs, key = { i, t -> "$i${t.id.v}" }) { i, t ->
            TrackLine(t, From.Mix, t.id.v == on, { g.deck.play(p.songs, i, From.Mix) })
        }
    }
}
