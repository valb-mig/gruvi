package gruvi.app

import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.painter.BitmapPainter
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
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import dev.nucleusframework.composenativetray.tray.api.Tray
import gruvi.infra.dbus.Bus
import gruvi.infra.dbus.Mpris
import gruvi.infra.os.Dirs
import gruvi.ui.LocalGraph
import gruvi.ui.Root
import gruvi.ui.Shell
import gruvi.ui.kit.Theme
import gruvi.ui.player.Float
import gruvi.ui.res.R
import gruvi.ui.res.mini
import gruvi.ui.res.next
import gruvi.ui.res.prev
import gruvi.ui.res.quit
import gruvi.ui.res.show
import gruvi.ui.res.toggle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.swing.Swing
import okio.Path.Companion.toOkioPath
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource

fun main(args: Array<String>) {
    name()
    if (!Bus.claim()) {
        Bus.raise()
        return
    }
    val g = Graph()
    val shell = Shell().apply { shown = "--tray" !in args }
    val ui = CoroutineScope(SupervisorJob() + Dispatchers.Swing)
    Mpris(g.deck, { ui.launch { shell.shown = true } }, { ui.launch { quit(g) } }, g.bg)
    Ping(g, shell, g.bg).start()
    application(exitProcessOnExit = true) {
        setSingletonImageLoaderFactory { ctx ->
            ImageLoader
                .Builder(ctx)
                .components { add(OkHttpNetworkFetcherFactory(callFactory = { g.ok })) }
                .memoryCache { MemoryCache.Builder().maxSizeBytes(96L * 1024 * 1024).build() }
                .diskCache {
                    DiskCache
                        .Builder()
                        .directory(Dirs.sub(Dirs.cache, "img").toOkioPath())
                        .maxSizeBytes(200L * 1024 * 1024)
                        .build()
                }.build()
        }
        CompositionLocalProvider(LocalGraph provides g) {
            Shelltray(g, shell)
            Main(g, shell)
            Mini(shell)
        }
    }
}

private var quitting = false

private fun quit(g: Graph) {
    if (quitting) return
    quitting = true
    g.close()
    Bus.close()
    kotlin.system.exitProcess(0)
}

private val icon by lazy {
    BitmapPainter(
        Graph::class.java
            .getResourceAsStream("/icon.png")!!
            .use { it.readBytes() }
            .decodeToImageBitmap(),
    )
}
private val glyph by lazy {
    BitmapPainter(
        Graph::class.java
            .getResourceAsStream("/tray.png")!!
            .use { it.readBytes() }
            .decodeToImageBitmap(),
    )
}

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
    Tray(
        icon = glyph,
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
    val state = rememberWindowState(size = DpSize(1280.dp, 820.dp), position = WindowPosition(Alignment.Center))
    Window(
        onCloseRequest = { shell.shown = false },
        state = state,
        visible = shell.shown,
        title = "gruvi",
        icon = icon,
        onKeyEvent = { keys(it, g, shell) },
    ) {
        val focused = LocalWindowInfo.current.isWindowFocused
        LaunchedEffect(focused) { shell.focused = focused }
        DisposableEffect(Unit) { onDispose { shell.focused = false } }
        if (shell.shown) Theme { Root(shell) }
    }
}

@Composable
private fun ApplicationScope.Mini(shell: Shell) {
    val state = rememberWindowState(size = DpSize(340.dp, 100.dp), position = WindowPosition(Alignment.BottomEnd))
    if (!shell.mini) return
    Window(
        onCloseRequest = { shell.mini = false },
        state = state,
        title = "gruvi mini",
        icon = icon,
        undecorated = true,
        resizable = false,
        alwaysOnTop = true,
        focusable = true,
    ) {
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
    val ctrl = e.isCtrlPressed
    when {
        e.key == Key.Spacebar && !ctrl -> g.deck.toggle()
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

private fun name() {
    runCatching {
        val tk = java.awt.Toolkit.getDefaultToolkit()
        val f = tk.javaClass.getDeclaredField("awtAppClassName")
        f.isAccessible = true
        f.set(tk, "gruvi")
    }
}
