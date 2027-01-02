package gruvi.app

import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.compose.setSingletonImageLoaderFactory
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import dev.nucleusframework.composenativetray.tray.api.Tray
import gruvi.infra.dbus.Bus
import gruvi.infra.dbus.Mpris
import gruvi.infra.os.Dirs
import gruvi.infra.os.Os
import gruvi.infra.os.Solo
import gruvi.infra.win.Caption
import gruvi.infra.win.Frame
import gruvi.infra.win.Scheme
import gruvi.infra.win.Song
import gruvi.infra.win.Taskbar
import gruvi.infra.win.Zone
import gruvi.jvm.update.Updater
import gruvi.ui.Call
import gruvi.ui.Flash
import gruvi.ui.LocalGraph
import gruvi.ui.LocalZone
import gruvi.ui.Root
import gruvi.ui.Shell
import gruvi.ui.kit.Theme
import gruvi.ui.kit.bitmap
import gruvi.ui.kit.logo
import gruvi.ui.player.Float
import gruvi.ui.res.R
import gruvi.ui.res.mini
import gruvi.ui.res.next
import gruvi.ui.res.prev
import gruvi.ui.res.quit
import gruvi.ui.res.show
import gruvi.ui.res.toggle
import gruvi.ui.res.update_go
import gruvi.ui.res.update_note
import gruvi.ui.settings.News
import gruvi.ui.share.receive
import gruvi.ui.share.uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.swing.Swing
import kotlinx.coroutines.withContext
import okio.Path.Companion.toOkioPath
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import java.awt.GraphicsEnvironment
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent

fun main(args: Array<String>) {
    if (Solo.QUIT in args) return solo.stop()
    name()
    val link = args.filterNot { it.startsWith("--") }.firstNotNullOfOrNull(::uri)
    if (!solo.claim(link.orEmpty())) return
    if (Os.windows) System.getProperty("jpackage.app-path")?.let(Scheme::bind)
    val g = Graph()
    val shell =
        Shell().apply {
            shown = "--tray" !in args
            intro = shown
        }
    val ui = CoroutineScope(SupervisorJob() + Dispatchers.Swing)
    val open: (String) -> Unit = { t -> uri(t)?.let { ui.launch { receive(g, shell, it) } } }
    val raise = { ui.launch { shell.raise() } }
    solo.serve { t ->
        when {
            t == Solo.QUIT -> ui.launch { quit(g) }
            t.isBlank() -> raise()
            else -> open(t)
        }
    }
    Mpris(g.deck, { raise() }, { ui.launch { quit(g) } }, open, g.bg)
    if (Os.windows) Song(g.deck.now, Dirs.run.resolve("now.json")).start(g.bg)
    link?.let(open)
    if (!Os.windows) Ping(g, shell, g.bg).start()
    ui.launch {
        g.updater.state.collect { s ->
            val r = (s as? Updater.State.Fresh)?.release ?: return@collect
            val v = g.updater.version(r) ?: return@collect
            if (!g.updater.first(r)) return@collect
            shell.call =
                Call(getString(R.string.update_go)) {
                    shell.nav.tab(gruvi.ui.Key.Settings)
                    g.updater.pull()
                }
            shell.note = getString(R.string.update_note, v.toString())
        }
    }
    ui.launch {
        g.updater.news.filterNotNull().collect { r ->
            shell.sheets.open { News(r) }
            g.updater.read()
        }
    }
    application(exitProcessOnExit = true) {
        setSingletonImageLoaderFactory { ctx ->
            ImageLoader
                .Builder(ctx)
                .components { add(OkHttpNetworkFetcherFactory(callFactory = { g.ok })) }
                .memoryCache { MemoryCache.Builder().maxSizeBytes(48L * 1024 * 1024).build() }
                .diskCache {
                    DiskCache
                        .Builder()
                        .directory(Dirs.sub(Dirs.cache, "img").toOkioPath())
                        .maxSizeBytes(200L * 1024 * 1024)
                        .build()
                }.build()
        }
        CompositionLocalProvider(LocalGraph provides g) {
            Rest(shell)
            Shelltray(g, shell)
            Main(g, shell)
            Mini(shell)
        }
    }
}

private val solo = Solo(Dirs.run.resolve("gruvi.sock"))
private var quitting = false
private const val REST = 10_000L
private const val SWEEP = 10 * 60_000L

private fun quit(g: Graph) {
    if (quitting) return
    quitting = true
    g.close()
    solo.close()
    Bus.close()
    kotlin.system.exitProcess(0)
}

@Composable
private fun Rest(shell: Shell) {
    val ctx = LocalPlatformContext.current
    LaunchedEffect(shell.shown, shell.focused) {
        if (shell.shown && shell.focused) return@LaunchedEffect
        delay(REST)
        if (!shell.shown) SingletonImageLoader.get(ctx).memoryCache?.clear()
        while (true) {
            withContext(Dispatchers.Default) { System.gc() }
            delay(SWEEP)
        }
    }
}

fun glyph(light: Boolean) = if (light) "/tray-dark.png" else "/tray.png"

@Composable
private fun ApplicationScope.Shelltray(
    g: Graph,
    shell: Shell,
) {
    val labels =
        listOf(
            stringResource(R.string.show),
            stringResource(R.string.toggle),
            stringResource(R.string.next),
            stringResource(R.string.prev),
            stringResource(R.string.mini),
            stringResource(R.string.quit),
        )
    val light by produceState(false) {
        if (Os.windows) {
            while (true) {
                value = Taskbar.light()
                delay(5_000)
            }
        }
    }
    val icon = remember(light) { bitmap(glyph(light)) }
    Tray(
        icon = icon,
        tooltip = "gruvi",
        primaryAction = { shell.shown = !shell.shown },
        menuContent = {
            Item(labels[0]) { shell.shown = true }
            Divider()
            Item(labels[1]) { g.deck.toggle() }
            Item(labels[2]) { g.deck.next() }
            Item(labels[3]) { g.deck.prev() }
            Divider()
            Item(labels[4]) { shell.mini = !shell.mini }
            Divider()
            Item(labels[5]) { quit(g) }
        },
    )
}

@Composable
private fun ApplicationScope.Main(
    g: Graph,
    shell: Shell,
) {
    val state = rememberWindowState(size = fit(), position = WindowPosition(Alignment.Center))
    Window(
        onCloseRequest = { shell.shown = false },
        state = state,
        visible = shell.shown,
        title = "gruvi",
        icon = logo,
        onKeyEvent = { keys(it, g, shell) },
    ) {
        val focused = LocalWindowInfo.current.isWindowFocused
        LaunchedEffect(focused) { shell.focused = focused }
        LaunchedEffect(shell.front) { if (shell.front > 0) window.toFront() }
        DisposableEffect(Unit) { onDispose { shell.focused = false } }
        val zone = remember { if (Os.windows) Zone() else null }
        Chrome(zone)
        CompositionLocalProvider(LocalZone provides zone) { if (shell.shown) Theme { Root(shell) } }
    }
}

@Composable
private fun FrameWindowScope.Chrome(zone: Zone? = null) {
    if (!Os.windows) return
    DisposableEffect(window) {
        val frame = zone?.let(::Frame)
        val dress: () -> Unit = {
            Caption.paint(window)
            frame?.hook(window)
        }
        val opened =
            object : WindowAdapter() {
                override fun windowOpened(e: WindowEvent) = dress()
            }
        if (window.isDisplayable) dress()
        window.addWindowListener(opened)
        onDispose { window.removeWindowListener(opened) }
    }
}

@Composable
private fun ApplicationScope.Mini(shell: Shell) {
    val state = rememberWindowState(size = DpSize(360.dp, 104.dp), position = WindowPosition(Alignment.BottomEnd))
    if (!shell.mini) return
    Window(
        onCloseRequest = { shell.mini = false },
        state = state,
        title = "gruvi mini",
        icon = logo,
        undecorated = true,
        resizable = false,
        alwaysOnTop = true,
        focusable = true,
    ) {
        Chrome()
        Theme {
            WindowDraggableArea {
                Float(
                    open = {
                        shell.mini = false
                        shell.shown = true
                    },
                    close = { shell.mini = false },
                )
            }
        }
    }
}

private fun keys(
    e: KeyEvent,
    g: Graph,
    shell: Shell,
): Boolean {
    if (e.type != KeyEventType.KeyDown) return false
    if (shell.intro) {
        shell.intro = false
        return true
    }
    val ctrl = e.isCtrlPressed
    when {
        e.key == Key.Spacebar && !ctrl -> {
            val now = g.deck.now.value
            g.deck.toggle()
            if (now.track != null) shell.flash = Flash(if (now.playing) Flash.Kind.Pause else Flash.Kind.Play)
        }
        e.key == Key.Escape -> return shell.back()
        e.key == Key.F && ctrl -> shell.search()
        e.key == Key.DirectionRight && ctrl -> g.deck.next()
        e.key == Key.DirectionLeft && ctrl -> g.deck.prev()
        e.key == Key.DirectionRight -> g.deck.seek(g.deck.pos() + 10_000)
        e.key == Key.DirectionLeft -> g.deck.seek((g.deck.pos() - 10_000).coerceAtLeast(0))
        e.key == Key.DirectionUp && ctrl -> g.deck.volume(g.deck.now.value.volume + 5)
        e.key == Key.DirectionDown && ctrl -> g.deck.volume(g.deck.now.value.volume - 5)
        e.key == Key.L && ctrl -> g.like()
        e.key == Key.Q && ctrl -> quit(g)
        e.key == Key.W && ctrl -> shell.shown = false
        else -> return false
    }
    return true
}

private fun fit(): DpSize {
    val area = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
    return DpSize(minOf(1280f, area.width * 0.92f).dp, minOf(820f, area.height * 0.92f).dp)
}

private fun name() {
    runCatching {
        val tk = java.awt.Toolkit.getDefaultToolkit()
        val f = tk.javaClass.getDeclaredField("awtAppClassName")
        f.isAccessible = true
        f.set(tk, "gruvi")
    }
}
