package gruvi.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class Bare { Search, Library, Likes, Moods, Taste, Saved, History, Queue }

enum class Bones { Home, Library, Rows, Year, Groups }

private val ink = Color(0xFFFFFCF5)
private val hand = ink.copy(alpha = 0.55f)
private val bone = Color(0x0DFFFCF5)
private val seam = Color(0x17FFFCF5)
private val frame = Color(0x24FFFCF5)
private val card = RoundedCornerShape(32.dp)
private val head
    @Composable get() = Kit.t.head.copy(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)

private val heights = listOf(0.3f, 0.55f, 0.4f, 0.7f, 0.5f, 0.85f, 0.6f, 0.45f, 0.75f, 0.9f, 0.65f, 1f)

private fun bright(
    x: Float,
    y: Float,
    r: Float,
) = Brush.linearGradient(listOf(Color.White, Color(0xFF8F8D88)), Offset(x - r, y - r), Offset(x + r, y + r))

private fun glow(
    x: Float,
    y: Float,
) = Glow(Offset(x, y), ink, 0.35f)

private val round get() = orb(68f, 66f, 38f)

private val square get() = slab(30f, 28f, 106f, 104f, 22f)

private fun DrawScope.line(vararg p: Float) {
    val path =
        Path().apply {
            moveTo(p[0], p[1])
            for (i in 2 until p.size step 2) lineTo(p[i], p[i + 1])
        }
    drawPath(path, hand, style = Stroke(4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.sun() = drawCircle(bright(112f, 40f, 22f), 22f, Offset(112f, 40f))

private fun DrawScope.disc() {
    val c = Offset(112f, 42f)
    drawCircle(bright(c.x, c.y, 24f), 24f, c)
    drawCircle(Color(0xFF8F8D88), 6f, c)
    drawCircle(Color.White, 2.5f, c)
}

private fun scene(b: Bare): Scene =
    when (b) {
        Bare.Search -> {
            val big = sparkle(114f, 36f, 28f)
            Scene(
                listOf(union(orb(70f, 60f, 34f), stadium(Offset(97.5f, 87.5f), Offset(111.7f, 101.7f), 9f))),
                listOf(glow(104f, 46f)),
                back = { drawPath(big, bright(114f, 36f, 28f)) },
                front = {
                    drawCircle(ink.copy(alpha = 0.12f), 25f, Offset(70f, 60f), style = Stroke(2f))
                    drawPath(sparkle(34f, 24f, 10f), ink)
                    drawPath(sparkle(140f, 76f, 7f), ink)
                },
            )
        }
        Bare.Library ->
            Scene(listOf(square), listOf(glow(108f, 46f)), back = { disc() }, front = {
                line(52f, 48f, 52f, 84f)
                line(62f, 48f, 62f, 84f)
                line(72f, 52f, 72f, 84f)
                line(80f, 50f, 88f, 82f)
            })
        Bare.Likes ->
            Scene(listOf(round), listOf(glow(104f, 52f)), back = { drawPath(heart(114f, 44f, 25f), bright(114f, 42f, 26f)) }, front = {
                line(76f, 80f, 76f, 48f, 88f, 52f)
                drawCircle(hand, 8f, Offset(68f, 80f), style = Stroke(4f))
            })
        Bare.Moods ->
            Scene(listOf(square), listOf(glow(106f, 46f)), back = { sun() }, front = {
                line(54f, 46f, 82f, 46f)
                line(54f, 86f, 82f, 86f)
                val sand =
                    Path().apply {
                        moveTo(58f, 46f)
                        cubicTo(58f, 62f, 78f, 70f, 78f, 86f)
                        moveTo(78f, 46f)
                        cubicTo(78f, 62f, 58f, 70f, 58f, 86f)
                    }
                drawPath(sand, hand, style = Stroke(4f, cap = StrokeCap.Round))
            })
        Bare.Taste ->
            Scene(listOf(round), listOf(glow(106f, 46f)), back = {
                drawPath(sparkle(112f, 36f, 22f), bright(112f, 36f, 22f))
                drawCircle(ink.copy(alpha = 0.8f), 3.5f, Offset(138f, 60f))
            }, front = {
                line(48f, 60f, 48f, 72f)
                line(58f, 52f, 58f, 80f)
                line(68f, 46f, 68f, 86f)
                line(78f, 54f, 78f, 78f)
                line(88f, 60f, 88f, 72f)
            })
        Bare.Saved ->
            Scene(listOf(square), listOf(glow(106f, 46f)), back = { sun() }, front = {
                line(68f, 46f, 68f, 80f)
                line(54f, 68f, 68f, 82f, 82f, 68f)
            })
        Bare.History -> {
            val play =
                Path().apply {
                    moveTo(100f, 18f)
                    lineTo(136f, 40f)
                    lineTo(100f, 62f)
                    close()
                }
            Scene(listOf(round), listOf(glow(108f, 44f)), back = {
                val b = bright(118f, 40f, 22f)
                drawPath(play, b)
                drawPath(play, b, style = Stroke(6f, join = StrokeJoin.Round))
            }, front = {
                line(68f, 66f, 68f, 46f)
                line(68f, 66f, 82f, 74f)
                drawCircle(ink.copy(alpha = 0.7f), 3.5f, Offset(68f, 66f))
            })
        }
        Bare.Queue ->
            Scene(listOf(square), listOf(glow(108f, 46f)), back = { disc() }, front = {
                line(50f, 52f, 86f, 52f)
                line(50f, 66f, 86f, 66f)
                line(50f, 80f, 72f, 80f)
            })
    }

@Composable
fun Hollow(
    bare: Bare,
    bones: Bones,
    title: String,
    sub: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Box(modifier.fillMaxWidth().height(520.dp).padding(horizontal = Space.l)) {
        Skeleton(bones, Modifier.fillMaxWidth())
        Column(
            Modifier
                .align(Alignment.Center)
                .widthIn(max = 440.dp)
                .shadow(24.dp, card)
                .clip(card)
                .background(Kit.c.bg)
                .border(1.dp, frame, card)
                .padding(Space.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            Frost(remember(bare) { scene(bare) }, Modifier.width(96.dp))
            T(title, style = head, align = TextAlign.Center, lines = 2)
            T(sub, style = Kit.t.body, color = Kit.c.sub, align = TextAlign.Center, lines = 3)
            Row(Modifier.padding(top = Space.s), horizontalArrangement = Arrangement.spacedBy(Space.s), content = actions)
        }
    }
}

@Composable
private fun Bone(
    modifier: Modifier,
    shape: Shape = RoundedCornerShape(Radius.xl),
) = Box(modifier.background(bone, shape).border(1.dp, seam, shape))

@Composable
private fun Skeleton(
    b: Bones,
    modifier: Modifier,
) {
    Column(
        modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(Brush.verticalGradient(0.15f to Color.Black, 0.9f to Color.Transparent), blendMode = BlendMode.DstIn)
            },
        verticalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        when (b) {
            Bones.Home -> {
                Row(Modifier.fillMaxWidth().height(180.dp), horizontalArrangement = Arrangement.spacedBy(Space.l)) {
                    Bone(Modifier.weight(1.7f).fillMaxHeight())
                    Bone(Modifier.weight(1f).fillMaxHeight())
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Space.l)) { repeat(6) { Bone(Modifier.size(96.dp), CircleShape) } }
                Row(Modifier.fillMaxWidth().height(140.dp), horizontalArrangement = Arrangement.spacedBy(Space.l)) {
                    repeat(3) { Bone(Modifier.weight(1f).fillMaxHeight()) }
                }
            }
            Bones.Library -> {
                Row(Modifier.fillMaxWidth().height(200.dp), horizontalArrangement = Arrangement.spacedBy(Space.l)) {
                    Bone(Modifier.weight(1.7f).fillMaxHeight())
                    Bone(Modifier.weight(1f).fillMaxHeight())
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.l)) {
                    repeat(6) { Bone(Modifier.weight(1f).aspectRatio(1f), RoundedCornerShape(Radius.l)) }
                }
            }
            Bones.Rows ->
                repeat(8) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                        Bone(Modifier.size(48.dp), RoundedCornerShape(Radius.s))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                            Bone(Modifier.fillMaxWidth(0.5f).height(12.dp), CircleShape)
                            Bone(Modifier.fillMaxWidth(0.25f).height(12.dp), CircleShape)
                        }
                    }
                }
            Bones.Year -> {
                Bone(Modifier.fillMaxWidth().height(160.dp), card)
                Row(
                    Modifier.fillMaxWidth().height(180.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                ) {
                    heights.forEach { Bone(Modifier.weight(1f).fillMaxHeight(it), RoundedCornerShape(Radius.m)) }
                }
            }
            Bones.Groups -> {
                Bone(Modifier.fillMaxWidth().height(220.dp), card)
                Row(Modifier.fillMaxWidth().height(180.dp), horizontalArrangement = Arrangement.spacedBy(Space.l)) {
                    repeat(2) { Bone(Modifier.weight(1f).fillMaxHeight()) }
                }
            }
        }
    }
}
