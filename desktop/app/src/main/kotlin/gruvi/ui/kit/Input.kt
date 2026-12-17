package gruvi.ui.kit

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Field(
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    focus: FocusRequester = remember { FocusRequester() },
    icon: Boolean = true,
    big: Boolean = false,
    style: TextStyle? = null,
    onDone: () -> Unit = {},
) {
    var edit by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val shown = if (edit.text == value) edit else TextFieldValue(value, TextRange(value.length))
    val text = style ?: if (big) Kit.t.body.copy(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium) else Kit.t.body
    Row(
        if (big) {
            modifier.height(56.dp)
        } else {
            modifier
                .height(44.dp)
                .clip(RoundedCornerShape(Radius.m))
                .background(Kit.c.raised)
                .padding(start = Space.m, end = Space.xs)
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (big) Space.m else Space.s),
    ) {
        if (icon) Glyph(Icons.Search, size = if (big) 22.dp else 18.dp, tint = Kit.c.sub)
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) T(hint, style = text, color = if (big) Kit.c.faint else Kit.c.sub)
            BasicTextField(
                value = shown,
                onValueChange = {
                    edit = it
                    if (it.text != value) onChange(it.text)
                },
                singleLine = true,
                textStyle = text.copy(color = Kit.c.text),
                cursorBrush = SolidColor(Kit.c.text),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onDone() }, onDone = { onDone() }),
                modifier =
                Modifier.fillMaxWidth().focusRequester(focus).onPreviewKeyEvent {
                    if (it.type == KeyEventType.KeyDown && it.key == Key.Enter) {
                        onDone()
                        true
                    } else {
                        false
                    }
                },
            )
        }
        if (value.isNotEmpty()) Ghost(Icons.Close, { onChange("") }, glyph = 16.dp)
    }
}

@Composable
fun Seek(
    pos: Long,
    len: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    bare: Boolean = false,
) {
    var drag by remember { mutableStateOf<Float?>(null) }
    val f = drag ?: if (len > 0) (pos.toFloat() / len).coerceIn(0f, 1f) else 0f
    val hover = remember { MutableInteractionSource() }
    val on by hover.collectIsHoveredAsState()
    val k = animateFloatAsState(if (on || drag != null) 1f else 0f, tween(150), label = "seek")
    val rest = if (bare) Kit.c.glass else Kit.c.line
    val fill = Kit.c.text
    Box(
        modifier
            .fillMaxWidth()
            .height(if (bare) 10.dp else 24.dp)
            .hoverable(hover)
            .pointerHoverIcon(PointerIcon.Hand)
            .pointerInput(len) {
                detectHorizontalDragGestures(
                    onDragStart = { drag = (it.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = {
                        drag?.let { onSeek((it * len).toLong()) }
                        drag = null
                    },
                    onDragCancel = { drag = null },
                ) { c, _ -> drag = (c.position.x / size.width).coerceIn(0f, 1f) }
            }.pointerInput(len) {
                detectTapGestures { onSeek((it.x / size.width * len).toLong()) }
            }.drawBehind {
                val h = if (bare) (2 + 2 * k.value).dp.toPx() else (3 + k.value).dp.toPx()
                val y = if (bare) size.height - h / 2 else size.height / 2
                val x = size.width * f
                val cap = if (bare) StrokeCap.Butt else StrokeCap.Round
                drawLine(rest, Offset(0f, y), Offset(size.width, y), h, cap)
                drawLine(fill, Offset(0f, y), Offset(x, y), h, cap)
                if (!bare) drawCircle(fill, (5 + 2 * k.value).dp.toPx(), Offset(x, y))
            },
    )
}

fun clock(ms: Long?): String {
    if (ms == null || ms < 0) return "-:--"
    val s = ms / 1000
    val h = s / 3600
    val m = (s % 3600) / 60
    val ss = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, ss) else "%d:%02d".format(m, ss)
}

fun span(ms: Long): String {
    val m = ms / 60_000
    return if (m >= 60) "${m / 60} h ${m % 60} min" else "$m min"
}
