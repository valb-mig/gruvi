package gruvi.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import gruvi.infra.win.Zone
import gruvi.ui.Flash
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalZone
import gruvi.ui.Root
import gruvi.ui.Shell
import gruvi.ui.Side
import gruvi.ui.common.ListPick
import gruvi.ui.common.TrackMenu
import gruvi.ui.kit.Theme
import gruvi.ui.lib.Make
import gruvi.ui.player.Float
import gruvi.ui.player.Sources
import gruvi.ui.settings.News
import gruvi.update.Notes
import gruvi.update.Release
import kotlinx.coroutines.flow.first
import org.jetbrains.skia.EncodedImageFormat
import org.junit.Assume
import org.junit.Test
import java.io.File

private fun point(name: String) = System.getProperty(name)?.split(",")?.mapNotNull { it.toFloatOrNull() }?.takeIf { it.size == 2 }

class ShotTest {
    @Test
    fun shots() {
        Assume.assumeTrue(System.getProperty("shot") == "1")
        val g = Graph()
        val out = File("build/shots").apply { mkdirs() }
        val pages = (System.getProperty("pages") ?: "home").split(",")
        val vol = g.deck.now.value.volume
        val bar = if (System.getProperty("bar") == "1") Zone() else null
        var who: gruvi.track.Artist? = null
        if (System.getProperty("play") == "1") {
            g.deck.volume(0)
            val q = System.getProperty("query")?.ifBlank { null } ?: "deftones digital bath"
            val songs =
                kotlinx.coroutines.runBlocking {
                    gruvi.catalog.Link.id(q)?.let { listOfNotNull(g.catalog.track(it)) } ?: g.catalog.songs(q)
                }
            g.deck.play(songs, 0, gruvi.event.Ctx.From.Search)
            who = songs.first().artists.firstOrNull { it.id != null }
            Thread.sleep(6_000)
            System.getProperty("seek")?.toLongOrNull()?.let {
                g.deck.seek(it)
                Thread.sleep(2_000)
            }
        }
        for (p in pages) {
            val shell = Shell()
            when (p) {
                "search" -> shell.search()
                "library" -> shell.nav.tab(Key.Library)
                "likes" -> shell.nav.tab(Key.Likes)
                "moods" -> shell.nav.tab(Key.Moods)
                "taste" -> shell.nav.tab(Key.Taste)
                "diag" -> shell.nav.tab(Key.Diag)
                "settings" -> shell.nav.tab(Key.Settings)
                "saved" -> shell.nav.tab(Key.Saved)
                "recent" -> shell.nav.tab(Key.Recent)
                "queue" -> shell.nav.go(Key.Queue)
                "words" -> shell.side = Side.Words
                "full" -> shell.full = true
                "artist" -> who?.let { shell.nav.go(Key.Artist(it.id!!.v, it.name)) }
                else ->
                    when {
                        p.startsWith("search:") -> shell.search(p.removePrefix("search:"))
                        p.startsWith("sheet:") -> {
                            val t = kotlinx.coroutines.runBlocking { g.lib.recent(1).first().first() }
                            when (p.removePrefix("sheet:")) {
                                "menu" -> shell.sheets.open { TrackMenu(t, gruvi.event.Ctx.From.Other) }
                                "list" -> shell.sheets.open { ListPick(t) }
                                "make" -> shell.sheets.open { Make() }
                                "source" -> shell.sheets.open { Sources(t) }
                                "news" -> shell.sheets.open { News(sample) }
                            }
                        }
                        p.startsWith("mix:") -> shell.nav.go(Key.Mix(p.removePrefix("mix:")))
                        p.startsWith("album:") -> shell.nav.go(Key.Album(p.removePrefix("album:"), ""))
                        p.startsWith("list:") -> shell.nav.go(Key.Playlist(p.removePrefix("list:").toLong(), ""))
                    }
            }
            val scene =
                if (p == "mini") {
                    ImageComposeScene(720, 208, Density(2f)) {
                        CompositionLocalProvider(LocalGraph provides g) { Theme { Float({}, {}) } }
                    }
                } else {
                    ImageComposeScene(1280, System.getProperty("height")?.toIntOrNull() ?: 820, Density(1f)) {
                        CompositionLocalProvider(LocalGraph provides g, LocalZone provides bar) { Theme { Root(shell) } }
                    }
                }
            if (p == "dock") scene.sendPointerEvent(PointerEventType.Move, Offset(60f, 790f))
            val mouse = point("mouse")
            var t = 0L
            point("click")?.let { (x, y) ->
                repeat(10) {
                    scene.render(t)
                    Thread.sleep(200)
                    t += 200_000_000L
                }
                scene.sendPointerEvent(PointerEventType.Press, Offset(x, y))
                scene.sendPointerEvent(PointerEventType.Release, Offset(x, y))
            }
            repeat(40) {
                mouse?.let { (x, y) -> scene.sendPointerEvent(PointerEventType.Move, Offset(x + it % 2, y)) }
                scene.render(t)
                Thread.sleep(200)
                t += 200_000_000L
            }
            System.getProperty("flash")?.ifBlank { null }?.let { k ->
                shell.flash =
                    k.toIntOrNull()?.let { Flash(Flash.Kind.Level, it) } ?: Flash(Flash.Kind.valueOf(k.replaceFirstChar { it.uppercase() }))
                repeat(8) {
                    t += 16_000_000L
                    scene.render(t)
                }
            }
            val img = scene.render(t)
            File(out, "$p.png").writeBytes(img.encodeToData(EncodedImageFormat.PNG)!!.bytes)
            scene.close()
            println("shot $p")
        }
        g.deck.volume(vol)
        Thread.sleep(500)
        g.close()
    }
}

private val sample =
    Release(
        "desktop-v0.5.0",
        0,
        "https://github.com/valb-mig/gruvi/releases/tag/desktop-v0.5.0",
        emptyList(),
        Notes(
            listOf(
                "Folhas pretas com cabeçalho, ações rápidas e linhas com hover",
                "Nova playlist com a capa ao lado do nome",
                "Paleta de busca com resultados enquanto digita",
                "Biblioteca em preto, com a playlist ouvida por último num palco",
                "Seus Moods em preto, com o ano em barras",
            ),
            listOf("Campo de busca mantém o cursor no fim ao reabrir", "Fila não quebra ao trocar por uma fila menor"),
        ),
    )
