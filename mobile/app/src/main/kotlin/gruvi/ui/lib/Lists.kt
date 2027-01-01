package gruvi.ui.lib

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.event.Ctx.From
import gruvi.infra.media.Deck.Cue
import gruvi.lib.Playlist
import gruvi.lib.Saves
import gruvi.mix.Discover
import gruvi.share.Pack
import gruvi.track.Art
import gruvi.track.Track
import gruvi.track.covers
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.Drag
import gruvi.ui.common.Find
import gruvi.ui.common.Hero
import gruvi.ui.common.Plays
import gruvi.ui.common.Poster
import gruvi.ui.common.Save
import gruvi.ui.common.Stuck
import gruvi.ui.common.Top
import gruvi.ui.common.TrackLine
import gruvi.ui.common.current
import gruvi.ui.common.faces
import gruvi.ui.common.facts
import gruvi.ui.common.grab
import gruvi.ui.common.lift
import gruvi.ui.home.huge
import gruvi.ui.kit.Action
import gruvi.ui.kit.Bare
import gruvi.ui.kit.Bones
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Ghost
import gruvi.ui.kit.Header
import gruvi.ui.kit.Hollow
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Line
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Option
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Space
import gruvi.ui.share.Scan
import gruvi.ui.share.send
import gruvi.util.soft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@UnstableApi
@Composable
private fun Tracks(
    title: String,
    flow: Flow<List<Track>>,
    from: From,
    back: Boolean,
    empty: @Composable () -> Unit,
    label: String? = null,
    more: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.(List<Track>) -> Unit)? = null,
    extra: (@Composable (Int, Track) -> Unit)? = null,
    art: Art? = null,
    move: ((Int, Int) -> Unit)? = null,
    below: (@Composable () -> Unit)? = null,
    head: (LazyListScope.() -> Unit)? = null,
) {
    val g = LocalGraph.current
    val list by remember(flow) { flow }.collectAsState(null)
    val states by remember { g.saves.states() }.collectAsState(emptyMap())
    val on = current()
    val state = rememberLazyListState()
    val drag = remember { Drag() }
    val top: @Composable () -> Unit = { Top(back = back, trail = { more?.invoke() }) }
    Box(Modifier.fillMaxSize().background(Kit.c.bg)) {
        LazyColumn(Modifier.fillMaxSize(), state, contentPadding = Pad) {
            val l = list
            if (l == null) {
                item { top() }
                return@LazyColumn
            }
            if (l.isEmpty()) {
                item {
                    Column {
                        top()
                        Hero(title, null, style = huge)
                    }
                }
                head?.invoke(this)
                item { empty() }
                return@LazyColumn
            }
            item {
                Poster(
                    title,
                    art ?: l.covers(1).firstOrNull(),
                    facts(l),
                    top,
                    label = label,
                    faces = faces(l, from),
                    actions =
                    l.takeIf { it.isNotEmpty() }?.let {
                        {
                            Plays({
                                g.deck.play(l, 0, from)
                            }, { g.deck.play(l, 0, from, shuffle = true) }, Modifier.padding(top = Space.s)) {
                                actions?.invoke(this, l)
                            }
                        }
                    },
                )
            }
            head?.invoke(this)
            if (l.isEmpty()) {
                item { empty() }
                return@LazyColumn
            }
            itemsIndexed(l, key = { i, t -> "$i${t.id.v}" }) { i, t ->
                TrackLine(
                    t,
                    from,
                    t.id.v == on,
                    { g.deck.play(l, i, from) },
                    n = i + 1,
                    saved = states[t.id] == Saves.State.Done,
                    cover = true,
                    extra = extra?.let { { it(i, t) } },
                    modifier = if (move == null) Modifier else Modifier.lift(drag, i),
                    grip = move?.let { Modifier.grab(drag, i, 0, l.lastIndex, it) },
                )
            }
            below?.let { b -> item { b() } }
        }
        list?.takeIf { it.isNotEmpty() }?.let { l -> Stuck(state, title, art?.let(::listOf) ?: l.covers()) { g.deck.play(l, 0, from) } }
    }
}

@UnstableApi
@Composable
fun Likes() {
    val g = LocalGraph.current
    Tracks(
        stringResource(R.string.likes),
        remember { g.lib.likes() },
        From.Likes,
        back = false,
        empty = {
            Hollow(Bare.Likes, Bones.Rows, stringResource(R.string.likes_empty), stringResource(R.string.likes_empty_sub)) { Find() }
        },
        actions = { Save(it) },
    )
}

@UnstableApi
@Composable
fun Recent() {
    val g = LocalGraph.current
    Tracks(stringResource(R.string.recent), remember { g.lib.recent(200) }, From.Recent, back = false, empty = {
        Hollow(Bare.History, Bones.Rows, stringResource(R.string.recent_empty), stringResource(R.string.home_empty_sub)) { Find() }
    })
}

@UnstableApi
@Composable
fun Saved() {
    val g = LocalGraph.current
    val sheets = LocalSheets.current
    val nav = LocalNav.current
    val queue by remember { g.saves.queue() }.collectAsState(emptyList())
    val run = remember { g.saves.run() }.collectAsState(null)
    val all = remember { mutableStateOf(false) }
    val drag = remember { Drag() }
    Tracks(
        stringResource(R.string.saved),
        remember { g.saves.done() },
        From.Saved,
        back = false,
        empty = {
            Hollow(Bare.Saved, Bones.Rows, stringResource(R.string.saved_empty), stringResource(R.string.saved_empty_sub)) {
                Action(stringResource(R.string.open_library), { nav.tab(Key.Library) }, icon = Icons.Library, main = true)
            }
        },
        extra = { _, t ->
            Option(Icons.Trash, stringResource(R.string.undownload), {
                g.bg.launch { g.saves.drop(listOf(t)) }
                sheets.close()
            }, tone = Kit.c.bad)
        },
        head = { saving(queue, run, all, drag) },
    )
}

@UnstableApi
@Composable
fun ListPage(k: Key.Playlist) {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val sheets = LocalSheets.current
    val ctx = LocalContext.current
    val id = Playlist.Id(k.id)
    val lists by remember(k.id) { g.lib.lists() }.collectAsState(null)
    val p = lists?.firstOrNull { it.id == id }
    val title = p?.name ?: k.name
    val songs by remember(k.id) { g.lib.list(id) }.collectAsState(null)
    val ready = songs?.isNotEmpty() == true
    var recs by remember(k.id) { mutableStateOf(emptyList<Track>()) }
    LaunchedEffect(k.id, ready) {
        val base = songs?.takeIf { ready } ?: return@LaunchedEffect
        recs = withContext(Dispatchers.IO) { soft { g.chef.extend(base, RECS) } }.orEmpty()
    }
    val have = songs.orEmpty().mapTo(HashSet()) { it.id }
    val left = recs.filter { it.id !in have }
    val photo =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
            u ?: return@rememberLauncherForActivityResult
            g.bg.launch { soft { ctx.contentResolver.openInputStream(u)?.use { it.readBytes() } }?.let { g.lib.cover(id, it) } }
        }
    val smart = { l: List<Track> ->
        g.bg.launch {
            val more = soft { g.chef.extend(l, (l.size / 3).coerceIn(3, 30)) }.orEmpty()
            val base = l.shuffled().map { Cue(it, From.Playlist) }
            val queue = Discover.weave(base, more.map { Cue(it, From.Smart, k.id.toString()) }, 3)
            withContext(Dispatchers.Main) { g.deck.cue(queue) }
        }
    }
    Tracks(
        title,
        remember(k.id) { g.lib.list(id) },
        From.Playlist,
        back = true,
        empty = {
            Hollow(Bare.Library, Bones.Rows, stringResource(R.string.list_empty), stringResource(R.string.list_empty_sub)) { Find() }
        },
        label = stringResource(R.string.list_label),
        art = p?.art,
        move = { a, b -> g.bg.launch { g.lib.move(id, a, b) } },
        below = left.takeIf { it.isNotEmpty() }?.let { r -> { Recs(id, r) } },
        more = {
            Ghost(Icons.More, {
                sheets.open {
                    Option(Icons.Edit, stringResource(R.string.rename), {
                        sheets.open { Make(title, p?.art, rename = { n -> g.bg.launch { g.lib.rename(id, n) } }) }
                    })
                    Option(Icons.Image, stringResource(R.string.photo_set), {
                        sheets.close()
                        photo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    })
                    if (p?.own == true) {
                        Option(Icons.Close, stringResource(R.string.photo_drop), {
                            sheets.close()
                            g.bg.launch { g.lib.cover(id, null) }
                        }, tone = Kit.c.sub)
                    }
                    Option(Icons.Share, stringResource(R.string.export_file), {
                        g.bg.launch {
                            val p = Pack.Songs(title, g.lib.list(id).first())
                            withContext(Dispatchers.Main) { p.send(ctx, title) }
                        }
                        sheets.close()
                    })
                    Option(Icons.Qr, stringResource(R.string.show_qr), {
                        sheets.open { Scan { Pack.Songs(title, g.lib.list(id).first()) } }
                    })
                    Option(Icons.Trash, stringResource(R.string.delete_list), {
                        g.bg.launch { g.lib.drop(id) }
                        sheets.close()
                        nav.back()
                    }, tone = Kit.c.bad)
                }
            }, tint = Kit.c.text)
        },
        actions = { l ->
            Btn(Icons.Smart, { smart(l) }, bg = Kit.c.raised)
            Btn(Icons.Plus, { sheets.open { Extend(id, l) } }, bg = Kit.c.raised)
            Save(l)
        },
        extra = { i, _ ->
            Option(Icons.Trash, stringResource(R.string.remove_from_list), {
                g.bg.launch { g.lib.remove(id, i) }
                sheets.close()
            }, tone = Kit.c.bad)
            if (i > 0) {
                Option(Icons.PlayNext, stringResource(R.string.move_up), {
                    g.bg.launch { g.lib.move(id, i, i - 1) }
                    sheets.close()
                })
            }
        },
    )
}

private const val RECS = 12

@UnstableApi
@Composable
private fun Recs(
    id: Playlist.Id,
    recs: List<Track>,
) {
    val g = LocalGraph.current
    Column(Modifier.padding(top = Space.l)) {
        Header(stringResource(R.string.list_recs), stringResource(R.string.extend_sub))
        recs.forEach { t ->
            Line(t.title, t.by, { g.deck.play(listOf(t), 0, From.Smart) }, art = t.art, trail = {
                Btn(Icons.AddCircle, { g.bg.launch { g.lib.add(id, t) } })
            })
        }
    }
}
