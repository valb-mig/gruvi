package gruvi.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.TooltipArea
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import gruvi.app.Graph
import gruvi.ui.album.AlbumPage
import gruvi.ui.artist.ArtistPage
import gruvi.ui.common.playing
import gruvi.ui.diag.Diag
import gruvi.ui.home.Home
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Ease
import gruvi.ui.kit.Entry
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Radius
import gruvi.ui.kit.SheetHost
import gruvi.ui.kit.Sheets
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.logo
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
import gruvi.ui.player.Dock
import gruvi.ui.player.Pane
import gruvi.ui.player.QueuePage
import gruvi.ui.player.Stage
import gruvi.ui.player.Volume
import gruvi.ui.player.pulse
import gruvi.ui.player.wave
import gruvi.ui.res.R
import gruvi.ui.res.find
import gruvi.ui.res.home
import gruvi.ui.res.library
import gruvi.ui.res.likes
import gruvi.ui.res.moods
import gruvi.ui.res.recent_short
import gruvi.ui.res.saved
import gruvi.ui.res.settings
import gruvi.ui.res.taste
import gruvi.ui.search.Finder
import gruvi.ui.settings.Settings
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

val LocalGraph = staticCompositionLocalOf<Graph> { error("graph") }

sealed interface Key {
    data object Home : Key

    data object Library : Key

    data object Likes : Key

    data object Recent : Key

    data object Queue : Key

    data object Diag : Key

    data object Settings : Key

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

enum class Side { Words }

class Call(
    val label: String,
    val run: () -> Unit,
)

@Stable
class Shell {
    var shown by mutableStateOf(true)
    var mini by mutableStateOf(false)
    var full by mutableStateOf(false)
    var side by mutableStateOf<Side?>(null)
    var find by mutableIntStateOf(0)
    var finder by mutableStateOf(false)
    var note by mutableStateOf<String?>(null)
    var flash by mutableStateOf<Flash?>(null)
    var call by mutableStateOf<Call?>(null)
    var focused by mutableStateOf(false)
    var front by mutableIntStateOf(0)
    var intro by mutableStateOf(false)
    var still by mutableStateOf(false)
    val stack = mutableStateListOf<Key>(Key.Home)
    val nav = Nav(stack)
    val sheets = Sheets()

    fun back(): Boolean =
        when {
            sheets.body != null -> {
                sheets.close()
                true
            }
            finder -> {
                finder = false
                true
            }
            full -> {
                full = false
                true
            }
            else -> nav.back()
        }

    fun raise() {
        shown = true
        front++
    }

    var seed by mutableStateOf("")

    fun search(q: String = "") {
        full = false
        finder = true
        seed = q
        find++
    }

    fun toggle(s: Side) {
        side = if (side == s) null else s
    }
}

val LocalShell = staticCompositionLocalOf<Shell> { error("shell") }

@Composable
fun Root(shell: Shell) {
    var spot by remember { mutableStateOf(Rect.Zero) }
    CompositionLocalProvider(LocalSheets provides shell.sheets, LocalNav provides shell.nav, LocalShell provides shell) {
        Intro(shell.intro, { spot }, { shell.intro = false }) {
            Frame(shell) { spot = it }
        }
    }
}

@Composable
private fun Frame(
    shell: Shell,
    mark: (Rect) -> Unit,
) {
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Kit.c.bg),
    ) {
        Column(Modifier.fillMaxSize()) {
            Head(shell.nav, mark)
            Row(Modifier.weight(1f).fillMaxWidth().padding(start = Space.s, bottom = Space.s)) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(end = Space.s)
                        .clip(RoundedCornerShape(Radius.l))
                        .background(Kit.c.surface),
                ) {
                    val top = shell.nav.top
                    key(top) { Entry { Page(top) } }
                }
                shell.side?.let {
                    Box(
                        Modifier
                            .width(360.dp)
                            .fillMaxHeight()
                            .padding(end = Space.s)
                            .clip(RoundedCornerShape(Radius.l))
                            .background(Kit.c.surface),
                    ) {
                        Pane(it)
                    }
                }
            }
        }
        Dock(Modifier.align(Alignment.BottomStart).padding(top = BAR))
        AnimatedVisibility(shell.full, enter = fadeIn(tween(180)), exit = fadeOut(tween(150))) {
            Stage { shell.full = false }
        }
        Finder(shell)
        SheetHost(shell.sheets)
        shell.note?.let {
            Note(it, shell.call) {
                shell.note = null
                shell.call = null
            }
        }
        Blink(shell)
        Caps(Modifier.align(Alignment.TopEnd), shell.full || shell.finder || shell.sheets.body != null, shell.full && shell.still)
    }
}

@Composable
private fun Page(k: Key) {
    when (k) {
        Key.Home -> Home()
        Key.Library -> Library()
        Key.Likes -> Likes()
        Key.Recent -> Recent()
        Key.Queue -> QueuePage()
        Key.Diag -> Diag()
        Key.Settings -> Settings()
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

private val tabs: List<Triple<Key, ImageVector, StringResource>> =
    listOf(
        Triple(Key.Home, Icons.Home, R.string.home),
        Triple(Key.Library, Icons.Library, R.string.library),
        Triple(Key.Moods, Icons.Hourglass, R.string.moods),
        Triple(Key.Taste, Icons.Wave, R.string.taste),
        Triple(Key.Recent, Icons.History, R.string.recent_short),
        Triple(Key.Likes, Icons.Heart, R.string.likes),
        Triple(Key.Saved, Icons.Download, R.string.saved),
    )

@Composable
private fun Head(
    nav: Nav,
    mark: (Rect) -> Unit,
) {
    val shell = LocalShell.current
    val open = { k: Key ->
        nav.tab(k)
        shell.full = false
    }
    val g = LocalGraph.current
    val run = remember { g.saves.run() }.collectAsState(null)
    val on = playing()
    val beat = pulse(on)
    val lit = animateFloatAsState(if (on) 1f else 0f, tween(700, easing = Ease), label = "wave")
    val ink = Kit.c.text
    Row(
        Modifier.fillMaxWidth().height(BAR).padding(start = Space.m, end = Space.m + caps()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.solid("mark").wave(beat, lit, ink).clip(RoundedCornerShape(Radius.m)).tap(press = 0.98f, lit = false) {
                open(Key.Home)
            }.padding(Space.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(logo, null, Modifier.size(30.dp).clip(RoundedCornerShape(7.dp)).onGloballyPositioned { mark(it.boundsInRoot()) })
            T("gruvi", style = Kit.t.title.copy(fontWeight = FontWeight.Bold))
        }
        Spacer(Modifier.width(Space.s))
        Box(Modifier.solid("search")) { Tab(Icons.Search, stringResource(R.string.find), shell.finder) { shell.search() } }
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.solid("tabs"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Volume()
            Spacer(Modifier.width(Space.s))
            tabs.forEach { (k, icon, label) ->
                Tab(
                    icon, stringResource(label), nav.tab == k,
                    if (k ==
                        Key.Saved
                    ) {
                        ({ run.value?.let { it.part ?: 0f } })
                    } else {
                        null
                    },
                ) { open(k) }
            }
            Spacer(Modifier.width(Space.s))
            Tab(Icons.Settings, stringResource(R.string.settings), nav.tab == Key.Settings) { open(Key.Settings) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Tab(
    icon: ImageVector,
    label: String,
    on: Boolean,
    ring: (() -> Float?)? = null,
    onClick: () -> Unit,
) {
    TooltipArea(
        {
            T(
                label,
                Modifier.clip(RoundedCornerShape(Radius.s)).background(Kit.c.raised).padding(horizontal = Space.m, vertical = 6.dp),
                style = Kit.t.sub,
            )
        },
        delayMillis = 400,
    ) {
        val tint = if (on) Kit.c.text else Kit.c.sub
        Btn(
            icon,
            onClick,
            ring?.let { Modifier.ring(it, Kit.c.text, Kit.c.line) } ?: Modifier,
            size = 40.dp,
            glyph = 20.dp,
            tint = tint,
            bg = if (on) Kit.c.raised else Color.Transparent,
        )
    }
}

@Composable
private fun Note(
    text: String,
    call: Call?,
    done: () -> Unit,
) {
    Box(Modifier.fillMaxSize().padding(bottom = 112.dp), contentAlignment = Alignment.BottomCenter) {
        Row(
            Modifier
                .clip(RoundedCornerShape(Radius.l))
                .background(Kit.c.raised)
                .tap(press = 1f, onClick = done)
                .padding(horizontal = Space.l, vertical = Space.m),
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            T(text, style = Kit.t.sub, color = if (call == null) Kit.c.text else Kit.c.sub)
            call?.let { c ->
                T(
                    c.label,
                    Modifier.tap(press = 1f) {
                        c.run()
                        done()
                    },
                    style = Kit.t.sub.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }
    }
    LaunchedEffect(text) {
        delay(if (call == null) 3_500 else 8_000)
        done()
    }
}
