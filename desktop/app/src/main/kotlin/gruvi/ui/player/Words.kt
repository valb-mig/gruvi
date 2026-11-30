package gruvi.ui.player

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gruvi.lyric.Lyric
import gruvi.track.Track
import gruvi.ui.LocalGraph
import gruvi.ui.common.Res
import gruvi.ui.common.load
import gruvi.ui.common.position
import gruvi.ui.kit.Busy
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.T
import gruvi.ui.kit.tap
import gruvi.ui.res.R
import gruvi.ui.res.no_lyrics
import gruvi.ui.res.no_lyrics_sub
import org.jetbrains.compose.resources.stringResource

@Composable
fun Words(t: Track) {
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
                is Lyric.Synced -> Synced(l)
                is Lyric.Plain ->
                    LazyColumn(Modifier.fillMaxSize()) {
                        item { T(l.text, style = Kit.t.head, color = Kit.c.sub, lines = Int.MAX_VALUE) }
                    }
                Lyric.None -> none()
            }
    }
}

@Composable
private fun Synced(l: Lyric.Synced) {
    val g = LocalGraph.current
    val pos by position(g.deck, 250)
    val at = l.at(pos)
    val list = rememberLazyListState()
    LaunchedEffect(at) { if (at >= 0) list.animateScrollToItem((at - 2).coerceAtLeast(0)) }
    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(vertical = 96.dp)) {
        itemsIndexed(l.lines) { i, line ->
            T(
                line.text.ifBlank { "♪" },
                Modifier
                    .padding(vertical = 8.dp)
                    .tap(press = 0.98f) { g.deck.seek(line.at) },
                style = Kit.t.title.copy(fontSize = 21.sp, lineHeight = 27.sp),
                color = if (i == at) Kit.c.text else Kit.c.faint,
                lines = 4,
            )
        }
    }
}
