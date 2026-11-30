package gruvi.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import gruvi.app.Graph
import gruvi.ui.album.AlbumPage
import gruvi.ui.artist.ArtistPage
import gruvi.ui.diag.Diag
import gruvi.ui.home.Home
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Radius
import gruvi.ui.kit.SheetHost
import gruvi.ui.kit.Sheets
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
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
import gruvi.ui.player.Bar
import gruvi.ui.player.Pane
import gruvi.ui.player.QueuePage
import gruvi.ui.player.Stage
import gruvi.ui.res.R
import gruvi.ui.res.diag
import gruvi.ui.res.find
import gruvi.ui.res.home
import gruvi.ui.res.library
import gruvi.ui.res.likes
import gruvi.ui.res.lists
import gruvi.ui.res.moods
import gruvi.ui.res.recent_short
import gruvi.ui.res.saved
import gruvi.ui.res.taste
import gruvi.ui.search.Search
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

val LocalGraph = staticCompositionLocalOf<Graph> { error("graph") }

sealed interface Key {
    data object Home : Key

    data object Library : Key

    data object Likes : Key

    data object Search : Key

    data object Recent : Key

    data object Queue : Key

    data object Diag : Key

    data class Artist(
        val id: String,
        val name: String,
    ) : Key

    data class Album(
        val id: String,
        val title: String,
    ) : Key

    data class Playlist(
        val id: Long,
        val name: String,
    ) : Key

    data class Mix(
        val id: String,
    ) : Key

    data object Taste : Key

    data object Saved : Key

    data object Moods : Key

    data class Phase(
        val from: String,
    ) : Key

    data class Recap(
        val year: Int,
        val month: Int,
    ) : Key
}

class Nav(
    private val stack: SnapshotStateList<Key>,
) {
    val top: Key get() = stack.last()
    val tab: Key get() = stack.first()
    val deep: Boolean get() = stack.size > 1

    fun go(k: Key) {
        if (stack.last() != k) stack.add(k)
    }

    fun back(): Boolean {
        if (stack.size <= 1) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    fun tab(k: Key) {
        stack.clear()
        stack.add(k)
    }
}

val LocalNav = staticCompositionLocalOf<Nav> { error("nav") }

enum class Side { Queue, Words }

@Stable
class Shell {
    var shown by mutableStateOf(true)
    var mini by mutableStateOf(false)
    var full by mutableStateOf(false)
    var side by mutableStateOf<Side?>(null)
    var find by mutableIntStateOf(0)
    var note by mutableStateOf<String?>(null)
    var focused by mutableStateOf(false)
    val stack = mutableStateListOf<Key>(Key.Home)
    val nav = Nav(stack)
    val sheets = Sheets()

    fun back(): Boolean =
        when {
            sheets.body != null -> {
                sheets.close()
                true
            }
            full -> {
                full = false
                true
            }
            else -> nav.back()
        }

    fun search() {
        full = false
        if (nav.top != Key.Search) nav.go(Key.Search)
        find++
    }

    fun toggle(s: Side) {
        side = if (side == s) null else s
    }
}

val LocalShell = staticCompositionLocalOf<Shell> { error("shell") }

@Composable
fun Root(shell: Shell) {
    CompositionLocalProvider(LocalSheets provides shell.sheets, LocalNav provides shell.nav, LocalShell provides shell) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Kit.c.bg),
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    Rail(shell.nav)
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(top = Space.s, end = Space.s)
                            .clip(RoundedCornerShape(Radius.l))
                            .background(Kit.c.surface),
                    ) {
                        Page(shell.nav.top)
                    }
                    shell.side?.let {
                        Box(
                            Modifier
                                .width(360.dp)
                                .fillMaxHeight()
                                .padding(top = Space.s, end = Space.s)
                                .clip(RoundedCornerShape(Radius.l))
                                .background(Kit.c.surface),
                        ) {
                            Pane(it)
                        }
                    }
                }
                Bar()
            }
            AnimatedVisibility(shell.full, enter = fadeIn(tween(180)), exit = fadeOut(tween(150))) {
                Stage { shell.full = false }
            }
            SheetHost(shell.sheets)
            shell.note?.let { Note(it) { shell.note = null } }
        }
    }
}

@Composable
private fun Page(k: Key) {
    when (k) {
        Key.Home -> Home()
        Key.Library -> Library()
        Key.Likes -> Likes()
        Key.Search -> Search()
        Key.Recent -> Recent()
        Key.Queue -> QueuePage()
        Key.Diag -> Diag()
        is Key.Artist -> ArtistPage(k)
        is Key.Album -> AlbumPage(k)
        is Key.Playlist -> ListPage(k)
        is Key.Mix -> MixPage(k)
        Key.Taste -> Taste()
        Key.Saved -> Saved()
        Key.Moods -> Moods()
        is Key.Phase -> PhasePage(k)
        is Key.Recap -> Story(k)
    }
}

@Composable
private fun Rail(nav: Nav) {
    val g = LocalGraph.current
    val shell = LocalShell.current
    val lists by remember { g.lib.lists() }.collectAsState(emptyList())
    val tabs: List<Triple<Key, ImageVector, StringResource>> =
        listOf(
            Triple(Key.Home, Icons.Home, R.string.home),
            Triple(Key.Search, Icons.Search, R.string.find),
            Triple(Key.Library, Icons.Library, R.string.library),
            Triple(Key.Likes, Icons.Heart, R.string.likes),
            Triple(Key.Moods, Icons.Hourglass, R.string.moods),
            Triple(Key.Taste, Icons.Wave, R.string.taste),
            Triple(Key.Saved, Icons.Download, R.string.saved),
            Triple(Key.Recent, Icons.History, R.string.recent_short),
            Triple(Key.Diag, Icons.Pulse, R.string.diag),
        )
    Column(
        Modifier
            .width(232.dp)
            .fillMaxHeight()
            .padding(horizontal = Space.s, vertical = Space.s),
    ) {
        T("gruvi", Modifier.padding(horizontal = Space.m, vertical = Space.m), style = Kit.t.title)
        tabs.forEach { (k, icon, label) ->
            Item(icon, stringResource(label), nav.tab == k) {
                if (k == Key.Search) shell.search()
                nav.tab(k)
                shell.full = false
            }
        }
        Spacer(Modifier.height(Space.l))
        T(
            stringResource(R.string.lists),
            Modifier.padding(horizontal = Space.m, vertical = Space.s),
            style = Kit.t.tiny,
            color = Kit.c.faint,
        )
        LazyColumn(Modifier.weight(1f)) {
            items(lists, key = { it.id.v }) { l ->
                val k = Key.Playlist(l.id.v, l.name)
                Item(null, l.name, nav.top == k) {
                    nav.tab(Key.Library)
                    nav.go(k)
                    shell.full = false
                }
            }
        }
    }
}

@Composable
private fun Item(
    icon: ImageVector?,
    label: String,
    on: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.m))
            .background(if (on) Kit.c.raised else Kit.c.bg)
            .tap(press = 0.98f, onClick = onClick)
            .padding(horizontal = Space.m, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        icon?.let { Glyph(it, size = 20.dp, tint = if (on) Kit.c.text else Kit.c.sub) }
        T(label, style = if (on) Kit.t.strong else Kit.t.body, color = if (on) Kit.c.text else Kit.c.sub)
    }
}

@Composable
private fun Note(
    text: String,
    done: () -> Unit,
) {
    Box(Modifier.fillMaxSize().padding(bottom = 112.dp), contentAlignment = Alignment.BottomCenter) {
        Row(
            Modifier
                .clip(RoundedCornerShape(Radius.l))
                .background(Kit.c.raised)
                .tap(press = 1f, onClick = done)
                .padding(horizontal = Space.l, vertical = Space.m),
        ) {
            T(text, style = Kit.t.sub)
        }
    }
    LaunchedEffect(text) {
        delay(3_500)
        done()
    }
}
