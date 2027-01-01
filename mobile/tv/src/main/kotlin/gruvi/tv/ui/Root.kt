package gruvi.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import gruvi.track.Track
import gruvi.tv.R
import gruvi.tv.ui.kit.Cover
import gruvi.tv.ui.kit.Glyph
import gruvi.tv.ui.kit.Icons
import gruvi.tv.ui.kit.Kit
import gruvi.tv.ui.kit.Space
import gruvi.tv.ui.kit.tap

@UnstableApi
@Composable
fun Root() {
    val nav = remember { Nav() }
    val hold = rememberSaveableStateHolder()
    val start = remember { FocusRequester() }
    var menu by remember { mutableStateOf<Track?>(null) }
    BackHandler(nav.deep, nav::back)
    LaunchedEffect(Unit) { runCatching { start.requestFocus() } }
    CompositionLocalProvider(LocalNav provides nav, LocalMenu provides { menu = it }) {
        val top = nav.top
        menu?.let { Menu(it) { menu = null } }
        if (top == Key.Player) {
            hold.SaveableStateProvider(top.toString()) { Player() }
            return@CompositionLocalProvider
        }
        Row(Modifier.fillMaxSize().background(Kit.c.bg)) {
            Rail(start)
            Box(Modifier.weight(1f).fillMaxHeight().focusGroup()) {
                hold.SaveableStateProvider(top.toString()) {
                    when (top) {
                        Key.Home -> Home()
                        Key.Search -> Search()
                        Key.Library -> Library()
                        Key.Likes -> Likes()
                        is Key.Mix -> MixPage(top)
                        is Key.Playlist -> ListPage(top)
                        is Key.Artist -> ArtistPage(top)
                        is Key.Album -> AlbumPage(top)
                        Key.Player -> Unit
                    }
                }
            }
        }
    }
}

@UnstableApi
@Composable
private fun Rail(start: FocusRequester) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val now by g.deck.now.collectAsState()
    Column(
        Modifier.fillMaxHeight().width(76.dp).background(Kit.c.surface).padding(vertical = 27.dp).focusGroup(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Tab(Icons.Home, stringResource(R.string.home), nav.root == Key.Home, Modifier.focusRequester(start)) { nav.tab(Key.Home) }
        Tab(Icons.Search, stringResource(R.string.search), nav.root == Key.Search) { nav.tab(Key.Search) }
        Tab(Icons.Library, stringResource(R.string.library), nav.root == Key.Library) { nav.tab(Key.Library) }
        Spacer(Modifier.weight(1f))
        now.track?.let { t ->
            val name = stringResource(R.string.playing)
            Cover(
                t.art,
                48.dp,
                Modifier.semantics { contentDescription = name }.tap(12.dp, 1.1f) { nav.go(Key.Player) }.padding(3.dp),
            )
        }
    }
}

@Composable
private fun Tab(
    icon: ImageVector,
    name: String,
    on: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .semantics { contentDescription = name }
            .tap(50.dp, 1.1f, onClick = onClick)
            .size(48.dp)
            .clip(CircleShape)
            .background(if (on) Kit.c.line else Color.Transparent),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(icon, size = 24.dp, tint = if (on) Kit.c.text else Kit.c.sub)
    }
}
