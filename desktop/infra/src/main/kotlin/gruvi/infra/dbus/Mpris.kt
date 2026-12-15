package gruvi.infra.dbus

import gruvi.infra.media.Deck
import gruvi.jvm.yt.Thumb
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.freedesktop.dbus.DBusPath
import org.freedesktop.dbus.interfaces.Properties
import org.freedesktop.dbus.types.Variant

class Mpris(
    private val deck: Deck,
    private val show: () -> Unit,
    private val exit: () -> Unit,
    private val open: (String) -> Unit,
    scope: CoroutineScope,
) : Root,
    Player,
    Properties {
    private var last = Deck.Now()

    init {
        Bus.conn?.let { c ->
            runCatching {
                c.requestBusName(Bus.NAME)
                c.exportObject(Bus.PATH, this)
            }
            scope.launch {
                deck.now.collect { n ->
                    val old = last
                    last = n
                    push(old, n)
                }
            }
        }
    }

    override fun getObjectPath(): String = Bus.PATH

    override fun raise() = show()

    override fun quit() = exit()

    override fun next() = deck.next()

    override fun previous() = deck.prev()

    override fun pause() = deck.pause()

    override fun playPause() = deck.toggle()

    override fun stop() = deck.pause()

    override fun play() = deck.resume()

    override fun seek(offset: Long) = moved(deck.pos() + offset / 1000)

    override fun setPosition(
        track: DBusPath,
        pos: Long,
    ) {
        if (track.path == tid(last)) moved(pos / 1000)
    }

    override fun openUri(uri: String) = open(uri)

    private fun moved(ms: Long) {
        val to = ms.coerceIn(0, last.len.takeIf { it > 0 } ?: Long.MAX_VALUE)
        deck.seek(to)
        runCatching { Bus.conn?.sendMessage(Player.Seeked(Bus.PATH, to * 1000)) }
    }

    @Suppress("UNCHECKED_CAST")
    override fun <A : Any?> Get(
        iface: String,
        name: String,
    ): A = all(iface)[name]?.value as A

    override fun <A : Any?> Set(
        iface: String,
        name: String,
        value: A,
    ) {
        when (name) {
            "Volume" -> (value as? Double)?.let { deck.volume((it * 100).toInt()) }
            "Shuffle" -> if ((value as? Boolean) != last.shuffle) deck.shuffle()
            "LoopStatus" -> {
                val want = loops.indexOf(value as? String).takeIf { it >= 0 } ?: return
                repeat((want - last.repeat + 3) % 3) { deck.repeat() }
            }
        }
    }

    override fun GetAll(iface: String): Map<String, Variant<*>> = all(iface)

    private fun all(iface: String): Map<String, Variant<*>> =
        if (iface == ROOT) root() else player(last) + ("Position" to Variant(deck.pos() * 1000))

    private fun root(): Map<String, Variant<*>> =
        mapOf(
            "CanQuit" to Variant(true),
            "CanRaise" to Variant(true),
            "HasTrackList" to Variant(false),
            "Identity" to Variant("gruvi"),
            "DesktopEntry" to Variant("gruvi"),
            "SupportedUriSchemes" to Variant(listOf("gruvi", "file"), "as"),
            "SupportedMimeTypes" to Variant(emptyList<String>(), "as"),
        )

    private fun player(n: Deck.Now): Map<String, Variant<*>> =
        mapOf(
            "PlaybackStatus" to Variant(status(n)),
            "LoopStatus" to Variant(loops[n.repeat.coerceIn(0, 2)]),
            "Rate" to Variant(1.0),
            "Shuffle" to Variant(n.shuffle),
            "Metadata" to Variant(meta(n), "a{sv}"),
            "Volume" to Variant(n.volume / 100.0),
            "MinimumRate" to Variant(1.0),
            "MaximumRate" to Variant(1.0),
            "CanGoNext" to Variant(n.track != null),
            "CanGoPrevious" to Variant(n.track != null),
            "CanPlay" to Variant(n.track != null),
            "CanPause" to Variant(n.track != null),
            "CanSeek" to Variant(n.track != null),
            "CanControl" to Variant(true),
        )

    private fun status(n: Deck.Now) =
        when {
            n.track == null -> "Stopped"
            n.playing || n.loading -> "Playing"
            else -> "Paused"
        }

    private fun tid(n: Deck.Now) =
        "/app/gruvi/track/" + (
            n.track
                ?.id
                ?.v
                ?.replace(Regex("[^A-Za-z0-9_]"), "_") ?: "none"
            )

    private fun meta(n: Deck.Now): Map<String, Variant<*>> {
        val t = n.track ?: return mapOf("mpris:trackid" to Variant(DBusPath("/org/mpris/MediaPlayer2/TrackList/NoTrack")))
        return buildMap {
            put("mpris:trackid", Variant(DBusPath(tid(n))))
            put("mpris:length", Variant(n.len * 1000))
            put("xesam:title", Variant(t.title))
            put("xesam:artist", Variant(t.artists.map { it.name }, "as"))
            t.album?.title?.let { put("xesam:album", Variant(it)) }
            t.art?.let { put("mpris:artUrl", Variant(Thumb.at(it.url, 544))) }
            put("xesam:url", Variant("https://music.youtube.com/watch?v=${t.id.v}"))
        }
    }

    private fun push(
        old: Deck.Now,
        n: Deck.Now,
    ) {
        val c = Bus.conn ?: return
        val a = player(old)
        val b = player(n)
        val diff = b.filter { (k, v) -> a[k]?.value != v.value }
        if (diff.isEmpty()) return
        runCatching { c.sendMessage(Properties.PropertiesChanged(Bus.PATH, PLAYER, diff, emptyList())) }
    }

    private companion object {
        const val ROOT = "org.mpris.MediaPlayer2"
        const val PLAYER = "org.mpris.MediaPlayer2.Player"
        val loops = listOf("None", "Track", "Playlist")
    }
}
