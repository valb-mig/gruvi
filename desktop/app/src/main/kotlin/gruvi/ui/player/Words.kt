package gruvi.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import gruvi.lyric.Line
import gruvi.lyric.Lyric
import gruvi.track.Track
import gruvi.ui.LocalGraph
import gruvi.ui.common.Res
import gruvi.ui.common.load
import gruvi.ui.common.position
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Ease
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.T
import gruvi.ui.kit.tap
import gruvi.ui.res.R
import gruvi.ui.res.no_lyrics
import gruvi.ui.res.no_lyrics_sub
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

@Composable
fun Words(
    t: Track,
    size: TextUnit = 22.sp,
    color: Color = Kit.c.text,
) {
    val g = LocalGraph.current
    val res by load(t.id) { g.lyrics.of(t) }
    val none = @Composable {
        Empty(
            Icons.Mic,
            stringResource(R.string.no_lyrics),
            stringResource(R.string.no_lyrics_sub),
        )
    }
    when (val r = res) {
        Res.Wait -> Busy()
        is Res.Err -> none()
        is Res.Ok ->
            when (val l = r.v) {
                is Lyric.Synced -> Synced(l, size, color)
                is Lyric.Plain ->
                    LazyColumn(Modifier.fillMaxSize().fade(), contentPadding = PaddingValues(vertical = 48.dp)) {
                        item { T(l.text, style = verse(size), color = color, lines = Int.MAX_VALUE) }
                    }
                Lyric.None -> none()
            }
    }
}

@Composable
private fun Synced(
    l: Lyric.Synced,
    size: TextUnit,
    color: Color,
) {
    val g = LocalGraph.current
    val pos by position(g.deck, 250)
    val at = l.at(pos)
    val list = rememberLazyListState()
    LaunchedEffect(at) { if (at >= 0) list.animateScrollToItem(at) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().fade(),
            state = list,
            contentPadding = PaddingValues(top = maxHeight * 0.3f, bottom = maxHeight * 0.65f),
        ) {
            itemsIndexed(l.lines) { i, line -> Verse(line, if (at < 0) 1 else i - at, size, color) { g.deck.seek(line.at) } }
        }
    }
}

@Composable
private fun Verse(
    line: Line,
    gap: Int,
    size: TextUnit,
    color: Color,
    onClick: () -> Unit,
) {
    val alpha =
        animateFloatAsState(
            when {
                gap == 0 -> 1f
                abs(gap) == 1 -> 0.42f
                gap < 0 -> 0.22f
                else -> 0.3f
            },
            tween(500, easing = Ease),
            label = "alpha",
        )
    val scale = animateFloatAsState(if (gap == 0) 1f else 0.94f, tween(500, easing = Ease), label = "scale")
    T(
        line.text.ifBlank { "♪" },
        Modifier
            .fillMaxWidth()
            .pointerHoverIcon(PointerIcon.Hand)
            .tap(press = 0.98f, onClick = onClick)
            .padding(vertical = size.value.dp * 0.4f)
            .graphicsLayer {
                this.alpha = alpha.value
                scaleX = scale.value
                scaleY = scale.value
                transformOrigin = TransformOrigin(0f, 0.5f)
            },
        style = verse(size),
        color = color,
        lines = 4,
    )
}

@Composable
private fun verse(
    size: TextUnit,
) = Kit.t.big.copy(fontSize = size, lineHeight = size * 1.25f, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.02).em)

private fun Modifier.fade(): Modifier =
    graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent {
        drawContent()
        drawRect(
            Brush.verticalGradient(0f to Color.Transparent, 0.14f to Color.Black, 0.8f to Color.Black, 1f to Color.Transparent),
            blendMode = BlendMode.DstIn,
        )
    }
