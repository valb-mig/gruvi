package gruvi.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.media3.common.util.UnstableApi
import gruvi.event.Ctx.From
import gruvi.track.Track
import gruvi.tv.R
import gruvi.tv.ui.kit.Cover
import gruvi.tv.ui.kit.Glyph
import gruvi.tv.ui.kit.Icons
import gruvi.tv.ui.kit.Kit
import gruvi.tv.ui.kit.Radius
import gruvi.tv.ui.kit.Space
import gruvi.tv.ui.kit.T
import gruvi.tv.ui.kit.tap

val LocalMenu = staticCompositionLocalOf<(Track) -> Unit> { error("menu") }

@UnstableApi
@Composable
fun Menu(
    t: Track,
    close: () -> Unit,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val liked by remember(t.id) { g.lib.liked(t.id) }.collectAsState(false)
    val first = remember { FocusRequester() }
    var held by remember { mutableStateOf(false) }
    val run = { act: () -> Unit ->
        close()
        act()
    }
    Dialog(close) {
        LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
        Column(
            Modifier
                .width(340.dp)
                .clip(RoundedCornerShape(Radius.xl))
                .background(Kit.c.raised)
                .padding(Space.m)
                .onPreviewKeyEvent { e ->
                    when {
                        e.nativeKeyEvent.repeatCount > 0 -> true.also { held = true }
                        held && e.type == KeyEventType.KeyUp -> true.also { held = false }
                        else -> false
                    }
                },
        ) {
            Row(
                Modifier.padding(start = Space.s, end = Space.s, top = Space.xs, bottom = Space.m),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.m),
            ) {
                Cover(t.art, 48.dp)
                Column(Modifier.weight(1f)) {
                    T(t.title, style = Kit.t.head)
                    T(t.by, style = Kit.t.sub, color = Kit.c.sub)
                }
            }
            Option(Icons.PlayNext, stringResource(R.string.play_next), Modifier.focusRequester(first)) {
                run { g.deck.after(t, From.Other) }
            }
            Option(Icons.ListAdd, stringResource(R.string.add_queue)) { run { g.deck.last(t, From.Other) } }
            Option(if (liked) Icons.Liked else Icons.Heart, stringResource(if (liked) R.string.unlike else R.string.like)) {
                run { g.love(t, !liked) }
            }
            t.artists.firstOrNull { it.id != null }?.let { a ->
                Option(Icons.User, stringResource(R.string.see_artist)) { run { nav.go(Key.Artist(a.id!!.v, a.name)) } }
            }
            t.album?.let { a ->
                a.id?.let { id -> Option(Icons.Disc, stringResource(R.string.see_album)) { run { nav.go(Key.Album(id.v, a.title)) } } }
            }
        }
    }
}

@Composable
private fun Option(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .tap(Radius.m, 1.02f, onClick = onClick)
            .padding(horizontal = Space.m, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Glyph(icon, size = 20.dp)
        T(label, style = Kit.t.strong)
    }
}
