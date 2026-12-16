package gruvi.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import gruvi.jvm.yt.Thumb
import gruvi.track.Art

@Composable
private fun Pic(
    art: Art?,
    px: Int,
    modifier: Modifier,
    fill: Color = Kit.c.raised,
    align: Alignment = Alignment.Center,
) {
    Box(modifier.background(fill), contentAlignment = Alignment.Center) {
        if (art == null) {
            Glyph(Icons.Music, size = 28.dp, tint = Kit.c.faint)
        } else {
            val req = ImageRequest.Builder(LocalContext.current).data(Thumb.at(art.url, px)).size(px).build()
            AsyncImage(
                model = req,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = align,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
fun Cover(
    art: Art?,
    size: Dp,
    modifier: Modifier = Modifier,
    round: Dp = Radius.s,
    circle: Boolean = false,
) {
    val px = with(LocalDensity.current) { size.roundToPx() }
    Pic(art, px, modifier.size(size).clip(if (circle) CircleShape else RoundedCornerShape(round)))
}

@Composable
fun Poster(
    art: Art?,
    modifier: Modifier = Modifier,
    round: Dp = Radius.l,
    circle: Boolean = false,
    ratio: Float = 1f,
) {
    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(ratio)) {
        val px = with(LocalDensity.current) { maxOf(maxWidth, maxHeight).roundToPx() }
        Pic(art, px, Modifier.matchParentSize().clip(if (circle) CircleShape else RoundedCornerShape(round)))
    }
}

@Composable
fun Bleed(
    art: Art?,
    base: Color,
    modifier: Modifier = Modifier,
    part: Float = 1f,
) {
    if (art == null) return
    BoxWithConstraints(modifier) {
        val w = maxWidth * part
        val px = with(LocalDensity.current) { maxOf(w, maxHeight).roundToPx() }
        val shade =
            Modifier.drawWithCache {
                val side = Brush.horizontalGradient(0f to base, 0.5f to Color.Transparent)
                val fade = Brush.verticalGradient(0.45f to Color.Transparent, 1f to base)
                onDrawWithContent {
                    drawContent()
                    if (part < 1f) drawRect(side)
                    drawRect(fade)
                }
            }
        Pic(art, px, Modifier.align(Alignment.TopEnd).width(w).fillMaxHeight().then(shade), Color.Transparent, BiasAlignment(0f, -0.45f))
    }
}

@Composable
fun Tile(
    title: String,
    sub: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 140.dp,
    circle: Boolean = false,
    long: (() -> Unit)? = null,
    mark: (@Composable () -> Unit)? = null,
    cover: @Composable () -> Unit,
) {
    Column(
        modifier.width(size).tap(long = long, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = if (circle) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        cover()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val align = if (circle) TextAlign.Center else null
            T(title, Modifier.weight(1f, fill = false), style = Kit.t.strong.copy(fontSize = 13.sp), align = align)
            mark?.invoke()
        }
        sub?.let { T(it, style = Kit.t.sub.copy(fontSize = 12.sp, lineHeight = 16.sp), color = Kit.c.sub, lines = 2) }
    }
}

@Composable
fun Card(
    art: Art?,
    title: String,
    sub: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 140.dp,
    circle: Boolean = false,
    long: (() -> Unit)? = null,
    mark: (@Composable () -> Unit)? = null,
) = Tile(title, sub, onClick, modifier, size, circle, long, mark) { Cover(art, size, round = Radius.l, circle = circle) }

@Composable
fun Wide(
    art: Art?,
    title: String,
    sub: String?,
    onClick: () -> Unit,
    width: Dp = 260.dp,
) = Tile(title, sub, onClick, size = width) { Poster(art, Modifier.width(width), round = Radius.l, ratio = 16f / 9f) }

@Composable
fun Lit(
    arts: List<Art?>,
    title: String,
    sub: String?,
    onClick: () -> Unit,
    wide: Boolean = false,
) {
    Column(
        Modifier.width(if (wide) 304.dp else 148.dp).tap(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Halo(arts, wide = wide) {
            Row(Modifier.padding(Space.l), verticalAlignment = Alignment.CenterVertically) {
                arts.firstOrNull { it != null }?.let {
                    Cover(it, 26.dp, circle = true)
                    Spacer(Modifier.width(Space.s))
                }
                T(title, style = Kit.t.head.copy(fontWeight = FontWeight.Bold))
            }
        }
        sub?.let { T(it, Modifier.padding(horizontal = Space.xs), style = Kit.t.sub, color = Kit.c.sub, lines = 2) }
    }
}

@Composable
fun Mosaic(
    arts: List<Art?>,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val four = arts.filterNotNull().distinct().take(4)
    if (four.size < 4) return Cover(four.firstOrNull(), size, modifier, round = Radius.l)
    val half = size / 2
    Column(modifier.size(size).clip(RoundedCornerShape(Radius.l))) {
        four.chunked(2).forEach { row ->
            Row { row.forEach { Cover(it, half, round = 0.dp) } }
        }
    }
}

@Composable
fun Header(
    title: String,
    sub: String? = null,
    icon: ImageVector? = null,
    onMore: (() -> Unit)? = null,
    aside: String? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onMore != null) Modifier.tap(press = 0.99f, onClick = onMore) else Modifier)
            .padding(horizontal = Space.l, vertical = Space.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let {
            Glyph(it, size = 22.dp)
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                T(title, Modifier.alignByBaseline(), style = Kit.t.head)
                aside?.let { T(it, Modifier.alignByBaseline(), style = Kit.t.body, color = Kit.c.sub) }
            }
            sub?.let { T(it, style = Kit.t.sub, color = Kit.c.sub) }
        }
        if (onMore != null) Glyph(Icons.Right, size = 18.dp, tint = Kit.c.faint)
    }
}

@Composable
fun Shelf(
    title: String,
    sub: String? = null,
    icon: ImageVector? = null,
    onMore: (() -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    Column {
        Header(title, sub, icon, onMore)
        LazyRow(
            contentPadding = PaddingValues(horizontal = Space.l),
            horizontalArrangement = Arrangement.spacedBy(Space.m),
            content = content,
        )
    }
}

@Composable
fun Line(
    title: String,
    sub: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    art: Art? = null,
    circle: Boolean = false,
    active: Boolean = false,
    lead: (@Composable () -> Unit)? = null,
    trail: (@Composable () -> Unit)? = null,
    long: (() -> Unit)? = null,
    below: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (active) Modifier.background(glass, RoundedCornerShape(Radius.m)) else Modifier)
            .tap(press = 0.985f, long = long, onClick = onClick)
            .padding(start = Space.l, end = Space.s, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        lead?.invoke()
        if (lead == null || art != null) Cover(art, 48.dp, circle = circle)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (active && lead == null) Glyph(Icons.Wave, size = 14.dp, tint = Kit.c.text)
                T(title, style = Kit.t.strong)
            }
            sub?.let { T(it, style = Kit.t.sub, color = Kit.c.sub) }
            below?.invoke()
        }
        trail?.invoke()
    }
}

@Composable
fun Gap(h: Dp = Space.l) = Spacer(Modifier.height(h))

val Pad = PaddingValues(bottom = 160.dp)
