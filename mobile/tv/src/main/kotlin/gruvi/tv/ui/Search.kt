package gruvi.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key.Companion.DirectionCenter
import androidx.compose.ui.input.key.Key.Companion.DirectionDown
import androidx.compose.ui.input.key.Key.Companion.DirectionLeft
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import gruvi.catalog.Found
import gruvi.catalog.Link
import gruvi.catalog.Scope
import gruvi.event.Ctx.From
import gruvi.tv.R
import gruvi.tv.ui.kit.Action
import gruvi.tv.ui.kit.Busy
import gruvi.tv.ui.kit.Glyph
import gruvi.tv.ui.kit.Icons
import gruvi.tv.ui.kit.Kit
import gruvi.tv.ui.kit.Note
import gruvi.tv.ui.kit.Shelf
import gruvi.tv.ui.kit.Space
import gruvi.tv.ui.kit.T
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val WAIT = 500L

@UnstableApi
@Composable
fun Search() {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val keys = LocalSoftwareKeyboardController.current
    val move = LocalFocusManager.current
    val field = remember { FocusRequester() }
    var q by rememberSaveable { mutableStateOf("") }
    var logged by rememberSaveable { mutableStateOf("") }
    val k = q.trim()
    val recent by remember { g.lib.searches() }.collectAsState(emptyList())
    val found by produceState<Found?>(null, k) {
        value = null
        if (k.isEmpty()) return@produceState
        if (Link.id(k) == null) delay(WAIT)
        value = withContext(Dispatchers.IO) { g.chef.find(k, Scope.All) }
    }
    val log = {
        if (k.isNotEmpty() && logged != k && Link.id(k) == null) {
            logged = k
            g.bg.launch { g.tracker.search(k) }
        }
    }
    LaunchedEffect(Unit) { if (q.isEmpty()) runCatching { field.requestFocus() } }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .padding(start = Space.xxl, end = Space.xxl, top = 27.dp, bottom = Space.s)
                .fillMaxWidth()
                .height(48.dp)
                .clip(CircleShape)
                .background(Kit.c.raised)
                .padding(horizontal = Space.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Glyph(Icons.Search, tint = Kit.c.sub)
            Box(Modifier.weight(1f)) {
                if (q.isEmpty()) T(stringResource(R.string.search_hint), color = Kit.c.sub)
                BasicTextField(
                    value = q,
                    onValueChange = { q = it },
                    singleLine = true,
                    textStyle = Kit.t.body.copy(color = Kit.c.text),
                    cursorBrush = SolidColor(Kit.c.text),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        log()
                        keys?.hide()
                        move.moveFocus(FocusDirection.Down)
                    }),
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .focusRequester(field)
                        .onPreviewKeyEvent { e ->
                            if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (e.key) {
                                DirectionDown -> move.moveFocus(FocusDirection.Down)
                                DirectionLeft -> q.isEmpty() && move.moveFocus(FocusDirection.Left)
                                DirectionCenter -> {
                                    keys?.show()
                                    true
                                }
                                else -> false
                            }
                        },
                )
            }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = Edge) {
            if (k.isEmpty()) {
                if (recent.isNotEmpty()) item { Words(stringResource(R.string.recents), recent) { q = it } }
                return@LazyColumn
            }
            val f = found
            if (f == null) {
                item { Busy() }
                return@LazyColumn
            }
            if (f.songs.isEmpty() && f.artists.isEmpty() && f.albums.isEmpty()) {
                item { Note(Icons.Search, stringResource(R.string.no_results), k) }
            }
            if (f.songs.isNotEmpty()) {
                item(key = "songs") {
                    Shelf(stringResource(R.string.songs)) {
                        tracks(f.songs) { list, i ->
                            log()
                            g.bg.launch { g.tracker.pick(list[i], k) }
                            g.deck.play(listOf(list[i]), 0, From.Search)
                            nav.go(Key.Player)
                        }
                    }
                }
            }
            if (f.artists.isNotEmpty()) item(key = "artists") { Shelf(stringResource(R.string.artists)) { faces(f.artists, nav) } }
            if (f.albums.isNotEmpty()) item(key = "albums") { Shelf(stringResource(R.string.albums)) { discs(f.albums, nav) } }
            val hints = f.hints.filterNot { it.equals(k, ignoreCase = true) }
            if (hints.isNotEmpty()) item(key = "hints") { Words(stringResource(R.string.search_for), hints) { q = it } }
        }
    }
}

@Composable
private fun Words(
    title: String,
    list: List<String>,
    pick: (String) -> Unit,
) {
    Shelf(title) { items(list.distinct(), key = { it }) { w -> Action(w, { pick(w) }) } }
}
