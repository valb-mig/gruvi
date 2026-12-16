package gruvi.ui.common

import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import gruvi.event.Ctx.From
import gruvi.infra.media.Deck
import gruvi.track.Art
import gruvi.track.Track
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.kit.Dash
import gruvi.ui.kit.Ghost
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Head
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Knob
import gruvi.ui.kit.Line
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Option
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Rule
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.clock
import gruvi.ui.kit.shown
import gruvi.ui.kit.tap
import gruvi.ui.lib.Make
import gruvi.ui.player.Sources
import gruvi.ui.res.R
import gruvi.ui.res.add_list
import gruvi.ui.res.add_queue
import gruvi.ui.res.go_album
import gruvi.ui.res.go_artist
import gruvi.ui.res.less
import gruvi.ui.res.like
import gruvi.ui.res.liked_short
import gruvi.ui.res.new_list
import gruvi.ui.res.play_next
import gruvi.ui.res.radio
import gruvi.ui.res.songs
import gruvi.ui.res.source_title
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource

@Composable
fun cover(): Art? {
    val deck = LocalGraph.current.deck
    val art = remember(deck) { deck.now.map { it.track?.art }.distinctUntilChanged() }
    return art.collectAsState(deck.now.value.track?.art).value
}

@Composable
fun playing(): Boolean {
    val deck = LocalGraph.current.deck
    val on = remember(deck) { deck.now.map { it.playing }.distinctUntilChanged() }
    return on.collectAsState(deck.now.value.playing).value
}

@Composable
fun current(): String? {
    val deck = LocalGraph.current.deck
    val id = remember(deck) { deck.now.map { it.track?.id?.v }.distinctUntilChanged() }
    return id
        .collectAsState(
            deck.now.value.track
                ?.id
                ?.v,
        ).value
}

@Composable
fun position(
    deck: Deck,
    every: Long = 500,
): State<Long> {
    val life = LocalLifecycleOwner.current.lifecycle
    return produceState(deck.pos(), deck, life) {
        life.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = deck.pos()
                if (deck.now.value.playing) delay(every) else withTimeoutOrNull(IDLE) { deck.now.first { it.playing } }
            }
        }
    }
}

private const val IDLE = 2_000L

@Composable
fun TrackLine(
    t: Track,
    from: From,
    active: Boolean,
    onPlay: () -> Unit,
    n: Int? = null,
    note: String? = null,
    saved: Boolean = false,
    cover: Boolean = n == null,
    extra: (@Composable () -> Unit)? = null,
    by: String? = t.by,
    modifier: Modifier = Modifier,
    grip: Modifier? = null,
) {
    val menu = menu(t, from, extra)
    val src = remember { MutableInteractionSource() }
    val shown = src.shown()
    val num: (@Composable () -> Unit)? =
        n?.let {
            {
                Box(contentAlignment = Alignment.Center) {
                    Num(it, active, Modifier.graphicsLayer { alpha = if (grip == null) 1f else 1f - shown.value })
                    grip?.let { g ->
                        Box(
                            Modifier.size(28.dp, 32.dp).graphicsLayer {
                                alpha = shown.value
                            }.then(g),
                            contentAlignment = Alignment.Center,
                        ) {
                            Glyph(Icons.Grip, size = 14.dp, tint = Kit.c.faint)
                        }
                    }
                }
            }
        }
    val side = n != null
    Line(
        modifier = if (grip == null) modifier else modifier.hoverable(src),
        title = t.title,
        sub = listOfNotNull(by?.ifBlank { null }, note ?: t.ms?.takeUnless { side }?.let(::clock)).joinToString(" · ").ifEmpty { null },
        onClick = onPlay,
        art = t.art.takeIf { cover },
        active = active,
        lead = num,
        trail = {
            if (side) t.ms?.let { T(clock(it), style = Kit.t.sub, color = Kit.c.sub) }
            if (saved) Glyph(Icons.Saved, size = 16.dp, tint = Kit.c.ok)
            Ghost(Icons.More, menu)
        },
        long = menu,
    )
}

@Composable
private fun Num(
    n: Int,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier.width(28.dp), contentAlignment = Alignment.Center) {
        if (active) Glyph(Icons.Wave, size = 16.dp, tint = Kit.c.text) else T("$n", style = Kit.t.sub, color = Kit.c.sub)
    }
}

@Composable
fun menu(
    t: Track,
    from: From = From.Other,
    extra: (@Composable () -> Unit)? = null,
): () -> Unit {
    val sheets = LocalSheets.current
    return { sheets.open { TrackMenu(t, from, extra) } }
}

@Composable
fun TrackMenu(
    t: Track,
    from: From,
    extra: (@Composable () -> Unit)? = null,
) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val sheets = LocalSheets.current
    val liked by remember(t.id) { g.lib.liked(t.id) }.collectAsState(false)
    Column {
        Head(t.art, t.title, listOfNotNull(t.by.ifBlank { null }, t.album?.title).joinToString(" · ").ifEmpty { null })
        Row(Modifier.padding(start = Space.l, end = Space.l, bottom = Space.s), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            Knob(Icons.PlayNext, stringResource(R.string.play_next), {
                g.deck.after(t, from)
                sheets.close()
            })
            Knob(Icons.Queue, stringResource(R.string.add_queue), {
                g.deck.last(t, from)
                sheets.close()
            })
            Knob(if (liked) Icons.Liked else Icons.Heart, stringResource(if (liked) R.string.liked_short else R.string.like), {
                g.bg.launch {
                    g.lib.like(t, !liked)
                    g.tracker.like(t, !liked)
                }
                sheets.close()
            }, on = liked)
        }
        Option(Icons.ListAdd, stringResource(R.string.add_list), { sheets.open { ListPick(t) } })
        Option(Icons.Radio, stringResource(R.string.radio), {
            g.deck.play(listOf(t), 0, From.Radio)
            sheets.close()
        })
        t.artists.firstOrNull { it.id != null }?.let { a ->
            Option(Icons.User, stringResource(R.string.go_artist), {
                sheets.close()
                nav.go(Key.Artist(a.id!!.v, a.name))
            })
        }
        t.album?.let { al ->
            al.id?.let { id ->
                Option(Icons.Disc, stringResource(R.string.go_album), {
                    sheets.close()
                    nav.go(Key.Album(id.v, al.title))
                })
            }
        }
        Rule(Modifier.padding(horizontal = Space.xl, vertical = Space.xs))
        Option(Icons.Wave, stringResource(R.string.source_title), { sheets.open { Sources(t) } })
        Option(Icons.Close, stringResource(R.string.less), {
            g.bg.launch {
                g.tracker.less(t)
                g.chef.refresh()
            }
            sheets.close()
        }, tone = Kit.c.sub)
        extra?.invoke()
    }
}

@Composable
fun ListPick(t: Track) {
    val g = LocalGraph.current
    val sheets = LocalSheets.current
    val lists by remember { g.lib.lists() }.collectAsState(emptyList())
    val shape = RoundedCornerShape(Radius.m)
    Column {
        Head(t.art, t.title, t.by.ifBlank { null }, label = stringResource(R.string.add_list))
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.s)
                .clip(shape)
                .tap(press = 0.985f, shape = shape) { sheets.open { Make(made = { g.lib.add(it, t) }) } }
                .padding(horizontal = Space.m, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                Dash(Radius.s)
                Glyph(Icons.Plus, size = 20.dp, tint = Kit.c.sub)
            }
            T(stringResource(R.string.new_list), style = Kit.t.strong)
        }
        LazyColumn {
            items(lists, key = { it.id.v }) { p ->
                Line(p.name, count(R.plurals.songs, p.size), {
                    g.bg.launch { g.lib.add(p.id, t) }
                    sheets.close()
                }, art = p.art)
            }
        }
    }
}
