package gruvi.tv.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import gruvi.jvm.yt.Thumb
import gruvi.track.Art
import gruvi.track.Track

@Composable
fun Cover(
    art: Art?,
    size: Dp,
    modifier: Modifier = Modifier,
    round: Dp = Radius.s,
    circle: Boolean = false,
    icon: ImageVector = Icons.Music,
) {
    val px = with(LocalDensity.current) { size.roundToPx() }
    Box(
        modifier.size(size).clip(if (circle) CircleShape else RoundedCornerShape(round)).background(Kit.c.raised),
        contentAlignment = Alignment.Center,
    ) {
        if (art == null) {
            Glyph(icon, size = size * 0.3f, tint = Kit.c.sub)
        } else {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data(Thumb.at(art.url, px)).size(px).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun Quilt(
    arts: List<Art>,
    size: Dp,
    modifier: Modifier,
) {
    Column(modifier.size(size).clip(RoundedCornerShape(Radius.m))) {
        arts.chunked(2).forEach { pair -> Row { pair.forEach { Cover(it, size / 2, round = 0.dp) } } }
    }
}

@Composable
fun Card(
    art: Art?,
    title: String,
    sub: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 128.dp,
    circle: Boolean = false,
    icon: ImageVector = Icons.Music,
    onHold: (() -> Unit)? = null,
    lines: Int = 1,
    arts: List<Art> = emptyList(),
) {
    val align = if (circle) TextAlign.Center else null
    Column(
        modifier.tap(onHold = onHold, onClick = onClick).padding(Space.s).width(size),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (arts.size == 4) {
            Quilt(arts, size, Modifier.padding(bottom = Space.xs))
        } else {
            Cover(art ?: arts.firstOrNull(), size, Modifier.padding(bottom = Space.xs), Radius.m, circle, icon)
        }
        T(title, Modifier.fillMaxWidth(), Kit.t.strong, align = align)
        T(sub.orEmpty(), Modifier.fillMaxWidth(), Kit.t.sub, Kit.c.sub, lines, align)
    }
}

@Composable
fun Shelf(
    title: String,
    modifier: Modifier = Modifier,
    inset: Dp = Space.xl,
    content: LazyListScope.() -> Unit,
) {
    Column(modifier.padding(top = Space.m)) {
        T(title, Modifier.padding(start = inset + Space.s, bottom = Space.xs), Kit.t.head)
        LazyRow(
            Modifier.focusRestorer(),
            contentPadding = PaddingValues(horizontal = inset, vertical = Space.s),
            horizontalArrangement = Arrangement.spacedBy(Space.xs),
            content = content,
        )
    }
}

@Composable
fun Line(
    t: Track,
    n: Int,
    on: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onHold: (() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .tap(Radius.m, 1.015f, onHold, onClick)
            .padding(horizontal = Space.m, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Box(Modifier.width(26.dp), contentAlignment = Alignment.Center) {
            if (on) Glyph(Icons.Wave, size = 18.dp) else T("$n", style = Kit.t.sub, color = Kit.c.sub)
        }
        Cover(t.art, 40.dp)
        Column(Modifier.weight(1f)) {
            T(t.title, style = Kit.t.strong)
            T(t.by, style = Kit.t.sub, color = Kit.c.sub)
        }
        T(clock(t.ms), style = Kit.t.sub, color = Kit.c.sub)
    }
}

@Composable
fun Action(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    main: Boolean = false,
) {
    val fg = if (main) Kit.c.bg else Kit.c.text
    Row(
        modifier
            .tap(50.dp, onClick = onClick)
            .padding(3.dp)
            .height(38.dp)
            .clip(CircleShape)
            .background(if (main) Kit.c.text else Kit.c.raised)
            .padding(horizontal = Space.l),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { Glyph(it, size = 18.dp, tint = fg) }
        T(label, style = Kit.t.strong, color = fg)
    }
}

@Composable
fun Note(
    icon: ImageVector,
    title: String,
    sub: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 80.dp, vertical = 72.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Glyph(icon, size = 44.dp, tint = Kit.c.sub)
        T(title, style = Kit.t.title, align = TextAlign.Center)
        T(sub, style = Kit.t.body, color = Kit.c.sub, align = TextAlign.Center, lines = 3)
        action?.let { Box(Modifier.padding(top = Space.m)) { it() } }
    }
}

@Composable
fun Busy(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = 72.dp), contentAlignment = Alignment.Center) {
        Glyph(Icons.Wave, size = 32.dp, tint = Kit.c.sub)
    }
}

fun clock(ms: Long?): String {
    if (ms == null || ms < 0) return "-:--"
    val s = ms / 1000
    val h = s / 3600
    val m = (s % 3600) / 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s % 60) else "%d:%02d".format(m, s % 60)
}
