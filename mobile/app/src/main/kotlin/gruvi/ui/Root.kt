package gruvi.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import gruvi.app.Graph
import gruvi.app.R
import gruvi.jvm.update.Updater
import gruvi.ui.album.AlbumPage
import gruvi.ui.artist.ArtistPage
import gruvi.ui.diag.Diag
import gruvi.ui.home.Home
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Radius
import gruvi.ui.kit.SheetHost
import gruvi.ui.kit.Sheets
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.ring
import gruvi.ui.kit.tap
import gruvi.ui.lib.Library
import gruvi.ui.lib.Likes
import gruvi.ui.lib.ListPage
import gruvi.ui.lib.Recent
import gruvi.ui.lib.Saved
import gruvi.ui.mix.MixPage
import gruvi.ui.mix.Taste
import gruvi.ui.moods.Moods
import gruvi.ui.moods.PhasePage
import gruvi.ui.moods.Story
import gruvi.ui.player.Full
import gruvi.ui.player.Mini
import gruvi.ui.player.QueuePage
import gruvi.ui.search.Search
import gruvi.ui.settings.Eq
import gruvi.ui.settings.News
import gruvi.ui.settings.Settings
import gruvi.update.Release
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull

val LocalGraph = staticCompositionLocalOf<Graph> { error("graph") }

sealed interface Key {
    data object Home : Key

    data object Library : Key

    data object Likes : Key

    data object Search : Key

    data object Recent : Key

    data object Queue : Key

    data object Diag : Key

    data object Eq : Key

    data object Settings : Key

    data class Artist(val id: String, val name: String) : Key

    data class Album(val id: String, val title: String) : Key

    data class Playlist(val id: Long, val name: String) : Key

    data class Mix(val id: String) : Key

    data object Taste : Key

    data object Saved : Key

    data object Moods : Key

    data class Phase(val from: String) : Key

    data class Recap(val year: Int, val month: Int) : Key
}

class Nav(private val stack: SnapshotStateList<Key>) {
    val top: Key get() = stack.last()
    val tab: Key get() = stack.first()

    fun go(k: Key) {
        if (stack.last() != k) stack.add(k)
    }

    fun back() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    fun tab(k: Key) {
        stack.clear()
        stack.add(k)
    }
}

val LocalNav = staticCompositionLocalOf<Nav> { error("nav") }

@UnstableApi
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Root() {
    val typing = WindowInsets.isImeVisible
    val sheets = remember { Sheets() }
    val stack = remember { mutableStateListOf<Key>(Key.Home) }
    val nav = remember { Nav(stack) }
    val activity = LocalActivity.current
    var full by remember { mutableStateOf(false) }
    val g = LocalGraph.current
    var tip by remember { mutableStateOf<Release?>(null) }
    LaunchedEffect(Unit) {
        g.updater.state.collect { s ->
            val r = (s as? Updater.State.Fresh)?.release ?: return@collect
            if (g.updater.first(r)) tip = r
        }
    }
    LaunchedEffect(Unit) {
        g.updater.news.filterNotNull().collect { n ->
            sheets.open { News(n) }
            g.updater.read()
        }
    }
    LaunchedEffect(Unit) {
        g.full.collect {
            if (it) {
                full = true
                g.full.value = false
            }
        }
    }
    val routes =
        entryProvider<Key> {
            entry<Key.Home> { Home() }
            entry<Key.Library> { Library() }
            entry<Key.Likes> { Likes() }
            entry<Key.Search> { Search() }
            entry<Key.Recent> { Recent() }
            entry<Key.Queue> { QueuePage() }
            entry<Key.Diag> { Diag() }
            entry<Key.Eq> { Eq() }
            entry<Key.Settings> { Settings() }
            entry<Key.Artist> { ArtistPage(it) }
            entry<Key.Album> { AlbumPage(it) }
            entry<Key.Playlist> { ListPage(it) }
            entry<Key.Mix> { MixPage(it) }
            entry<Key.Taste> { Taste() }
            entry<Key.Saved> { Saved() }
            entry<Key.Moods> { Moods() }
            entry<Key.Phase> { PhasePage(it) }
            entry<Key.Recap> { Story(it) }
        }
    CompositionLocalProvider(LocalSheets provides sheets, LocalNav provides nav) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Kit.c.bg),
        ) {
            BackHandler(stack.size == 1) { if (nav.tab != Key.Home) nav.tab(Key.Home) else activity?.moveTaskToBack(true) }
            Box(Modifier.fillMaxSize().imePadding()) {
                NavDisplay(backStack = stack, onBack = { nav.back() }, entryProvider = routes)
            }
            if (nav.top !is Key.Recap && !typing) {
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Kit.c.bg.copy(alpha = 0.92f), Kit.c.bg)),
                        ).navigationBarsPadding()
                        .padding(top = 20.dp),
                ) {
                    tip?.let { r ->
                        Note(
                            stringResource(R.string.update_note, g.updater.version(r).toString()),
                            stringResource(R.string.update_go),
                            {
                                nav.go(Key.Settings)
                                g.updater.pull()
                            },
                        ) { tip = null }
                    }
                    Mini { full = true }
                    Tabs(nav)
                }
            }
            BackHandler(full) { full = false }
            Full(full) { full = false }
            SheetHost(sheets)
        }
    }
}

@Composable
private fun ColumnScope.Note(
    text: String,
    label: String,
    go: () -> Unit,
    done: () -> Unit,
) {
    Row(
        Modifier
            .align(Alignment.CenterHorizontally)
            .padding(bottom = Space.s)
            .clip(RoundedCornerShape(Radius.l))
            .background(Kit.c.raised)
            .tap(press = 1f, onClick = done)
            .padding(horizontal = Space.l, vertical = Space.m),
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        T(text, style = Kit.t.sub, color = Kit.c.sub)
        T(
            label,
            Modifier.tap(press = 1f) {
                go()
                done()
            },
            style = Kit.t.sub.copy(fontWeight = FontWeight.SemiBold),
        )
    }
    LaunchedEffect(text) {
        delay(8_000)
        done()
    }
}

@Composable
private fun Tabs(nav: Nav) {
    val g = LocalGraph.current
    val run = remember { g.saves.run() }.collectAsState(null)
    val tabs: List<Pair<Key, ImageVector>> =
        listOf(
            Key.Home to Icons.Home,
            Key.Library to Icons.Library,
            Key.Likes to Icons.Heart,
            Key.Recent to Icons.History,
            Key.Saved to Icons.Download,
        )
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.l, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        tabs.forEach { (k, icon) ->
            val on = nav.tab == k
            val ring = if (k == Key.Saved) Modifier.ring({ run.value?.let { it.part ?: 0f } }, Kit.c.text, Kit.c.line) else Modifier
            Btn(icon, { nav.tab(k) }, ring, size = 48.dp, glyph = 24.dp, tint = if (on) Kit.c.text else Kit.c.faint)
        }
    }
}
