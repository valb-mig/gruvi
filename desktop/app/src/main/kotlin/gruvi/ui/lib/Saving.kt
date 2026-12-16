package gruvi.ui.lib

import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import gruvi.event.Ctx.From
import gruvi.lib.Saves
import gruvi.ui.LocalGraph
import gruvi.ui.common.Drag
import gruvi.ui.common.bytes
import gruvi.ui.common.grab
import gruvi.ui.common.lift
import gruvi.ui.kit.Action
import gruvi.ui.kit.Bar
import gruvi.ui.kit.Ghost
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Line
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.reveal
import gruvi.ui.kit.shown
import gruvi.ui.res.R
import gruvi.ui.res.retry
import gruvi.ui.res.save_held
import gruvi.ui.res.save_on
import gruvi.ui.res.saving_bad
import gruvi.ui.res.saving_fail
import gruvi.ui.res.saving_go
import gruvi.ui.res.saving_hint
import gruvi.ui.res.saving_left
import gruvi.ui.res.saving_less
import gruvi.ui.res.saving_more
import gruvi.ui.res.saving_none
import gruvi.ui.res.saving_pause
import gruvi.ui.res.saving_paused
import gruvi.ui.res.saving_stop
import gruvi.ui.res.saving_wait
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private const val SHOW = 5

fun LazyListScope.saving(
    queue: List<Saves.Item>,
    run: State<Saves.Run?>,
    all: MutableState<Boolean>,
    drag: Drag,
) {
    if (queue.isEmpty()) return
    val (bad, rest) = queue.partition { it.state == Saves.State.Fail }
    val shown = if (all.value) rest else rest.take(SHOW)
    item(key = "saving") { Head(queue, rest) }
    itemsIndexed(shown, key = { _, it -> "saving${it.track.id.v}" }) { i, it ->
        val g = LocalGraph.current
        Item(
            it, run, Modifier.lift(drag, i),
            Modifier.grab(drag, i, 0, shown.lastIndex) { a, b ->
                g.bg.launch { g.saves.move(shown[a].track.id, queue.indexOf(shown[b])) }
            },
        )
    }
    if (rest.size > SHOW) {
        item(key = "saving-more") {
            Link(stringResource(if (all.value) R.string.saving_less else R.string.saving_more, rest.size - SHOW)) {
                all.value = !all.value
            }
        }
    }
    if (bad.isNotEmpty()) {
        item(key = "saving-bad") {
            val g = LocalGraph.current
            Row(Modifier.panel().padding(start = Space.l, end = Space.s, top = Space.m), verticalAlignment = Alignment.CenterVertically) {
                T(stringResource(R.string.saving_bad), Modifier.weight(1f), style = Kit.t.sub, color = Kit.c.faint)
                Action(stringResource(R.string.retry), { g.bg.launch { g.saves.resume(bad.map { it.track.id }) } }, bg = Color.Transparent)
            }
        }
        items(bad, key = { "saving${it.track.id.v}" }) { Item(it, run, Modifier, null) }
    }
    item(key = "saving-end") {
        T(
            stringResource(R.string.saving_hint),
            Modifier.panel(end = true).padding(start = Space.l, end = Space.l, top = Space.m, bottom = Space.l),
            style = Kit.t.tiny,
            color = Kit.c.faint,
            lines = 2,
        )
    }
}

@Composable
private fun Head(
    queue: List<Saves.Item>,
    rest: List<Saves.Item>,
) {
    val g = LocalGraph.current
    val held = rest.isNotEmpty() && rest.none { it.state == Saves.State.Want }
    Row(
        Modifier.padding(top = Space.l).panel(top = true).padding(start = Space.xl, end = Space.s, top = Space.l, bottom = Space.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            T(stringResource(if (held) R.string.save_held else R.string.save_on), style = Kit.t.head)
            T(
                if (rest.isEmpty()) stringResource(R.string.saving_none) else stringResource(R.string.saving_left, rest.size),
                style = Kit.t.sub,
                color = Kit.c.sub,
            )
        }
        if (rest.isNotEmpty()) {
            val ids = rest.map { it.track.id }
            if (held) {
                Action(stringResource(R.string.saving_go), {
                    g.bg.launch { g.saves.resume(ids) }
                }, icon = Icons.Play, bg = Color.Transparent)
            } else {
                Action(stringResource(R.string.saving_pause), {
                    g.bg.launch { g.saves.pause(ids) }
                }, icon = Icons.Pause, bg = Color.Transparent)
            }
        }
        Action(stringResource(R.string.saving_stop), { g.bg.launch { g.saves.drop(queue.map { it.track }) } }, bg = Color.Transparent)
    }
}

@Composable
private fun Item(
    i: Saves.Item,
    run: State<Saves.Run?>,
    modifier: Modifier,
    grip: Modifier?,
) {
    val g = LocalGraph.current
    val t = i.track
    val now by remember(t.id) { derivedStateOf { run.value?.takeIf { it.id == t.id } } }
    val src = remember { MutableInteractionSource() }
    val shown = src.shown()
    val r = now
    val p = r?.part
    val state =
        when {
            r != null -> p?.let { "${(it * 100).toInt()}%" } ?: bytes(r.got)
            i.state == Saves.State.Pause -> stringResource(R.string.saving_paused)
            i.state == Saves.State.Fail -> stringResource(R.string.saving_fail)
            else -> stringResource(R.string.saving_wait)
        }
    val ids = listOf(t.id)
    Line(
        title = t.title,
        sub = listOfNotNull(t.by?.ifBlank { null }, state).joinToString(" · "),
        onClick = { g.deck.play(listOf(t), 0, From.Saved) },
        modifier = Modifier.panel().then(modifier).hoverable(src),
        art = t.art,
        lead = {
            Box(Modifier.size(20.dp, 32.dp).reveal(shown).then(grip ?: Modifier), contentAlignment = Alignment.Center) {
                if (grip != null) Glyph(Icons.Grip, size = 14.dp, tint = Kit.c.faint)
            }
        },
        trail = {
            Row(Modifier.reveal(shown, keep = r != null)) {
                when (i.state) {
                    Saves.State.Pause -> Ghost(Icons.Play, { g.bg.launch { g.saves.resume(ids) } })
                    Saves.State.Fail -> Ghost(Icons.Retry, { g.bg.launch { g.saves.resume(ids) } })
                    else -> Ghost(Icons.Pause, { g.bg.launch { g.saves.pause(ids) } })
                }
                Ghost(Icons.Close, { g.bg.launch { g.saves.drop(listOf(t)) } })
            }
        },
        below = r?.let { { Bar(p ?: 0f, Modifier.widthIn(max = 360.dp)) } },
    )
}

@Composable
private fun Link(
    label: String,
    onClick: () -> Unit,
) {
    Box(Modifier.panel().padding(start = Space.s)) {
        Action(label, onClick, bg = Color.Transparent)
    }
}

@Composable
private fun Modifier.panel(
    top: Boolean = false,
    end: Boolean = false,
): Modifier {
    val a = if (top) Radius.xl else 0.dp
    val b = if (end) Radius.xl else 0.dp
    return fillMaxWidth()
        .padding(horizontal = Space.s)
        .background(Kit.c.glass, RoundedCornerShape(a, a, b, b))
}
