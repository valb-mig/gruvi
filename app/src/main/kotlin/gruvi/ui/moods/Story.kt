package gruvi.ui.moods

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.Res
import gruvi.ui.common.load
import gruvi.ui.kit.Action
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Space
import kotlinx.coroutines.launch

private const val SLIDES = 8

@UnstableApi
@Composable
fun Story(k: Key.Recap) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    var i by rememberSaveable { mutableIntStateOf(0) }
    val res by load(k) { g.moods.recap(k.year, k.month) }
    Column(
        Modifier
            .fillMaxSize()
            .background(Kit.c.bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Bars(i)
        val r = (res as? Res.Ok)?.v
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = Space.l)
                .pointerInput(Unit) {
                    detectTapGestures { o -> i = if (o.x < size.width / 3f) (i - 1).coerceAtLeast(0) else (i + 1).coerceAtMost(SLIDES - 1) }
                },
            contentAlignment = Alignment.Center,
        ) {
            when {
                res is Res.Wait -> Busy()
                r == null -> Empty(Icons.Hourglass, stringResource(R.string.moods_empty), stringResource(R.string.moods_empty_sub))
                else -> Slide(r, i, layer)
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(Space.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Btn(Icons.Close, nav::back)
            if (r != null) {
                Action(stringResource(R.string.send), {
                    scope.launch { send(ctx, layer, "${r.year}-${r.month}-${i + 1}") }
                }, icon = Icons.Share, main = true)
            }
        }
    }
}

@Composable
private fun Bars(i: Int) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.l, vertical = Space.s),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(SLIDES) { n ->
            Box(
                Modifier
                    .weight(1f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (n <= i) Kit.c.text else Kit.c.line),
            )
        }
    }
}
