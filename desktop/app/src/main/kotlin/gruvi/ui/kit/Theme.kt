package gruvi.ui.kit

import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class Palette(
    val bg: Color,
    val surface: Color,
    val raised: Color,
    val line: Color,
    val text: Color,
    val sub: Color,
    val faint: Color,
    val ok: Color,
    val warn: Color,
    val bad: Color,
    val info: Color,
)

@Immutable
data class Type(
    val big: TextStyle,
    val title: TextStyle,
    val head: TextStyle,
    val body: TextStyle,
    val strong: TextStyle,
    val sub: TextStyle,
    val tiny: TextStyle,
)

object Space {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

object Radius {
    val s = 6.dp
    val m = 10.dp
    val l = 14.dp
    val xl = 22.dp
}

private fun font(
    name: String,
    w: FontWeight,
) = Font(name, Kit::class.java.getResourceAsStream("/font/$name.ttf")!!.use { it.readBytes() }, w)

private val inter =
    FontFamily(
        font("inter_regular", FontWeight.Normal),
        font("inter_medium", FontWeight.Medium),
        font("inter_semibold", FontWeight.SemiBold),
        font("inter_bold", FontWeight.Bold),
    )

private fun style(
    size: Int,
    weight: FontWeight,
    track: Float = 0f,
    height: Int = size + 6,
) = TextStyle(
    fontFamily = inter,
    fontSize = size.sp,
    fontWeight = weight,
    letterSpacing = track.sp,
    lineHeight = height.sp,
)

private val dark =
    Palette(
        bg = Color(0xFF000000),
        surface = Color(0xFF0E0E10),
        raised = Color(0xFF1C1C1F),
        line = Color(0xFF2A2A2E),
        text = Color(0xFFF5F5F7),
        sub = Color(0xFF8E8E93),
        faint = Color(0xFF55555A),
        ok = Color(0xFF30D158),
        warn = Color(0xFFFFD60A),
        bad = Color(0xFFFF453A),
        info = Color(0xFF0A84FF),
    )

private val type =
    Type(
        big = style(28, FontWeight.Bold, -0.6f, 34),
        title = style(22, FontWeight.SemiBold, -0.4f, 28),
        head = style(17, FontWeight.SemiBold, -0.2f),
        body = style(15, FontWeight.Normal),
        strong = style(15, FontWeight.Medium),
        sub = style(13, FontWeight.Normal),
        tiny = style(11, FontWeight.Medium, 0.2f, 14),
    )

private val LocalPalette = staticCompositionLocalOf { dark }
private val LocalType = staticCompositionLocalOf { type }

object Kit {
    val c: Palette
        @Composable get() = LocalPalette.current

    val t: Type
        @Composable get() = LocalType.current
}

@Composable
fun Theme(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalPalette provides dark,
        LocalType provides type,
        LocalTextSelectionColors provides TextSelectionColors(dark.text, dark.line),
        content = content,
    )
}
