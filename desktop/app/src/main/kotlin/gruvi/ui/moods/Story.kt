package gruvi.ui.moods

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalShell
import gruvi.ui.common.Res
import gruvi.ui.common.Top
import gruvi.ui.common.kept
import gruvi.ui.common.load
import gruvi.ui.kit.Action
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Space
import gruvi.ui.kit.tap
import gruvi.ui.res.R
import gruvi.ui.res.moods_empty
import gruvi.ui.res.moods_empty_sub
import gruvi.ui.res.send
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.input.key.Key as Keys

private const val SLIDES = 8

@Composable
fun Story(k: Key.Recap) {
    val g = LocalGraph.current
    val scope = rememberCoroutineScope()
    val shell = LocalShell.current
    val layer = rememberGraphicsLayer()
    val focus = remember { FocusRequester() }
    var i by rememberSaveable { mutableIntStateOf(0) }
    val go = { n: Int -> i = n.coerceIn(0, SLIDES - 1) }
    val res by load(k) { g.moods.recap(k.year, k.month) }
    val r = (res as? Res.Ok)?.v
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(
        Modifier
            .fillMaxSize()
            .background(Kit.c.bg)
            .focusRequester(focus)
            .focusable()
            .onKeyEvent { e ->
                when {
                    e.type != KeyEventType.KeyDown -> false
                    e.key == Keys.DirectionLeft -> true.also { go(i - 1) }
                    e.key == Keys.DirectionRight -> true.also { go(i + 1) }
                    else -> false
                }
            },
    ) {
        Top(
            trail =
            r?.let {
                {
                    Action(stringResource(R.string.send), {
                        scope.launch { kept(shell, send(layer, "${it.year}-${it.month}-${i + 1}")) }
                    }, icon = Icons.Share, main = true)
                }
            },
        )
        Bars(i, go)
        Row(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(Space.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.xl, Alignment.CenterHorizontally),
        ) {
            Btn(Icons.Left, { go(i - 1) }, size = 44.dp, glyph = 20.dp, bg = Kit.c.raised, enabled = r != null && i > 0)
            Box(Modifier.weight(1f, fill = false).fillMaxHeight(), contentAlignment = Alignment.Center) {
                when {
                    res is Res.Wait -> Busy()
                    r == null -> Empty(Icons.Hourglass, stringResource(R.string.moods_empty), stringResource(R.string.moods_empty_sub))
                    else -> Slide(r, i, layer, Modifier.tap(press = 1f) { go(i + 1) })
                }
            }
            Btn(Icons.Right, { go(i + 1) }, size = 44.dp, glyph = 20.dp, bg = Kit.c.raised, enabled = r != null && i < SLIDES - 1)
        }
    }
}

@Composable
private fun Bars(
    i: Int,
    go: (Int) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.l),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(SLIDES) { n ->
            Box(
                Modifier
                    .weight(1f)
                    .tap(press = 1f) { go(n) }
                    .padding(vertical = Space.s),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (n <= i) Kit.c.text else Kit.c.line),
                )
            }
        }
    }
}
