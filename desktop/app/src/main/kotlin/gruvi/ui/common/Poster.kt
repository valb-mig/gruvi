package gruvi.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gruvi.event.Ctx.From
import gruvi.track.Art
import gruvi.track.Track
import gruvi.track.acts
import gruvi.ui.LocalGraph
import gruvi.ui.kit.Backdrop
import gruvi.ui.kit.Faces
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Mosaic
import gruvi.ui.kit.Pill
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.span
import gruvi.ui.kit.tap
import gruvi.ui.res.R
import gruvi.ui.res.ends
import gruvi.ui.res.songs
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class Face(
    val art: Art?,
    val play: () -> Unit,
)

private val huge
    @Composable get() = Kit.t.big.copy(fontSize = 72.sp, lineHeight = 72.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-2.5).sp)

@Composable
fun facts(list: List<Track>): String {
    val songs = count(R.plurals.songs, list.size)
    if (list.isEmpty()) return songs
    val ms = list.sumOf { it.ms ?: 0 }
    val end = LocalTime.now().plusSeconds(ms / 1000).format(DateTimeFormatter.ofPattern("HH:mm"))
    return listOf(songs, span(ms), stringResource(R.string.ends, end)).joinToString(" · ")
}

@Composable
fun faces(
    list: List<Track>,
    from: From,
): List<Face> {
    val g = LocalGraph.current
    val acts = remember(list) { list.acts() }
    return acts.map { (a, songs) -> Face(a.art ?: songs.firstNotNullOfOrNull { it.art }) { g.deck.play(songs, 0, from) } }
}

@Composable
fun Poster(
    title: String,
    art: Art?,
    facts: String,
    top: @Composable () -> Unit,
    label: String? = null,
    sub: String? = null,
    faces: List<Face> = emptyList(),
    icon: (@Composable (Modifier) -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null,
    onSub: (() -> Unit)? = null,
    back: @Composable BoxScope.() -> Unit = { Backdrop(art, Kit.c.bg, Modifier.matchParentSize(), alpha = 0.42f, zoom = 1f, from = 0.5f) },
) {
    Box(Modifier.fillMaxWidth().heightIn(min = 400.dp)) {
        back()
        icon?.invoke(Modifier.align(Alignment.TopEnd).padding(top = 56.dp, end = Space.xl).width(180.dp))
        top()
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .widthIn(max = 720.dp)
                .padding(start = Space.xl, end = Space.xl, top = 112.dp, bottom = Space.s),
            verticalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            label?.let {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                    icon?.invoke(Modifier.width(40.dp))
                    T(it, style = Kit.t.sub.copy(fontWeight = FontWeight.SemiBold), color = Kit.c.sub)
                }
            }
            T(title, style = huge, lines = 2)
            sub?.let {
                val link = onSub?.let { go -> Modifier.tap(lit = false, onClick = go) } ?: Modifier
                T(it, link, style = Kit.t.body, color = Kit.c.sub, lines = 2)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                if (faces.isNotEmpty()) Faces(faces.map { it.art }, 28.dp, Kit.c.bg) { faces[it].play() }
                T(facts, style = Kit.t.sub, color = Kit.c.faint)
            }
            actions?.invoke()
        }
    }
}

@Composable
fun BoxScope.Stuck(
    state: LazyListState,
    title: String,
    arts: List<Art>,
    onPlay: () -> Unit,
) {
    val past by remember(state) { derivedStateOf { state.firstVisibleItemIndex > 0 } }
    val scope = rememberCoroutineScope()
    AnimatedVisibility(
        past,
        Modifier.align(Alignment.TopCenter).padding(top = Space.m),
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150)),
    ) {
        Pill({ scope.launch { state.animateScrollToItem(0) } }, onPlay, title) { Mosaic(arts, 32.dp) }
    }
}
