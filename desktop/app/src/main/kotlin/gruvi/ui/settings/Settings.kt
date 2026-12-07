package gruvi.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import gruvi.app.Build
import gruvi.share.Pack
import gruvi.source.Tier
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.LocalShell
import gruvi.ui.kit.Action
import gruvi.ui.kit.Field
import gruvi.ui.kit.Ghost
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.logo
import gruvi.ui.kit.tap
import gruvi.ui.mix.Novelty
import gruvi.ui.res.R
import gruvi.ui.res.advanced
import gruvi.ui.res.audio
import gruvi.ui.res.auto_sub
import gruvi.ui.res.diag
import gruvi.ui.res.diag_sub
import gruvi.ui.res.eco_sub
import gruvi.ui.res.guest
import gruvi.ui.res.guest_sub
import gruvi.ui.res.intake
import gruvi.ui.res.intake_sub
import gruvi.ui.res.max_sub
import gruvi.ui.res.my_name
import gruvi.ui.res.my_name_sub
import gruvi.ui.res.my_taste
import gruvi.ui.res.my_taste_sub
import gruvi.ui.res.name_first
import gruvi.ui.res.novelty
import gruvi.ui.res.novelty_sub
import gruvi.ui.res.open
import gruvi.ui.res.open_file
import gruvi.ui.res.paste_link
import gruvi.ui.res.picks
import gruvi.ui.res.quality
import gruvi.ui.res.quality_sub
import gruvi.ui.res.settings
import gruvi.ui.res.sharing
import gruvi.ui.res.version
import gruvi.ui.share.Ways
import gruvi.ui.share.pick
import gruvi.ui.share.receive
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import gruvi.ui.kit.Option as SheetOption

@Composable
fun Settings() {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val tier by g.settings.tier.collectAsState()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
        item {
            Column(Modifier.widthIn(max = 760.dp).padding(horizontal = Space.xxl, vertical = Space.xxl)) {
                T(stringResource(R.string.settings), Modifier.padding(bottom = Space.xl), style = Kit.t.big)
                Group(stringResource(R.string.audio)) {
                    Row(Modifier.padding(start = Space.l, end = Space.l, top = Space.m)) {
                        Label(stringResource(R.string.quality), stringResource(R.string.quality_sub))
                    }
                    Row(Modifier.fillMaxWidth().padding(Space.s), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                        Choice("Eco", stringResource(R.string.eco_sub), tier == Tier.Eco) { g.settings.tier(Tier.Eco) }
                        Choice("Auto", stringResource(R.string.auto_sub), tier == Tier.Auto) { g.settings.tier(Tier.Auto) }
                        Choice("Max", stringResource(R.string.max_sub), tier == Tier.Max) { g.settings.tier(Tier.Max) }
                    }
                }
                Group(stringResource(R.string.picks)) {
                    Option {
                        Label(stringResource(R.string.novelty), stringResource(R.string.novelty_sub))
                        Novelty(Modifier.width(300.dp))
                    }
                }
                Share()
                Group(stringResource(R.string.advanced)) {
                    Option({ nav.go(Key.Diag) }) {
                        Label(stringResource(R.string.diag), stringResource(R.string.diag_sub))
                        Glyph(Icons.Right, size = 18.dp, tint = Kit.c.faint)
                    }
                }
                Column(
                    Modifier.fillMaxWidth().padding(top = Space.xxl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Space.s),
                ) {
                    Image(logo, null, Modifier.size(56.dp).clip(RoundedCornerShape(13.dp)))
                    T(stringResource(R.string.version, Build.VERSION), style = Kit.t.tiny, color = Kit.c.faint)
                }
            }
        }
    }
}

@Composable
private fun Share() {
    val g = LocalGraph.current
    val shell = LocalShell.current
    val sheets = LocalSheets.current
    val guests by g.book.all().collectAsState()
    var me by remember { mutableStateOf(g.me) }
    val first = stringResource(R.string.name_first)
    Group(stringResource(R.string.sharing)) {
        Option {
            Label(stringResource(R.string.my_name), stringResource(R.string.my_name_sub))
            Field(
                me,
                {
                    me = it
                    g.me = it
                },
                "",
                Modifier.width(240.dp),
                icon = false,
            )
        }
        Option({
            val n = me.trim()
            if (n.isEmpty()) shell.note = first else sheets.open { Mine(n) }
        }) {
            Label(stringResource(R.string.my_taste), stringResource(R.string.my_taste_sub))
            Glyph(Icons.Right, size = 18.dp, tint = Kit.c.faint)
        }
        Option({ sheets.open { Intake { t -> g.bg.launch { receive(g, shell, t) } } } }) {
            Label(stringResource(R.string.intake), stringResource(R.string.intake_sub))
            Glyph(Icons.Right, size = 18.dp, tint = Kit.c.faint)
        }
        guests.forEach { u ->
            Option {
                Label(stringResource(R.string.guest, u.name), stringResource(R.string.guest_sub))
                Ghost(Icons.Trash, { g.forget(u.name) })
            }
        }
    }
}

@Composable
private fun Mine(name: String) {
    val g = LocalGraph.current
    val title = stringResource(R.string.guest, name)
    Column(Modifier.padding(bottom = Space.s)) {
        T(title, Modifier.padding(horizontal = Space.xl, vertical = Space.m), style = Kit.t.head)
        Ways(title) { Pack.Taste(g.chef.portrait(name)) }
    }
}

@Composable
private fun Intake(go: (String) -> Unit) {
    val sheets = LocalSheets.current
    var link by remember { mutableStateOf("") }
    val title = stringResource(R.string.intake)
    val send = {
        if (link.isNotBlank()) {
            sheets.close()
            go(link)
        }
    }
    Column(Modifier.padding(bottom = Space.s)) {
        T(title, Modifier.padding(horizontal = Space.xl, vertical = Space.m), style = Kit.t.head)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            Field(link, { link = it }, stringResource(R.string.paste_link), Modifier.weight(1f), icon = false, onDone = send)
            Action(stringResource(R.string.open), send, main = true)
        }
        SheetOption(Icons.File, stringResource(R.string.open_file), {
            sheets.close()
            pick(title)?.let(go)
        })
    }
}

@Composable
private fun Group(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    T(title, Modifier.padding(start = Space.xs, top = Space.xl, bottom = Space.s), style = Kit.t.sub, color = Kit.c.sub)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.l))
            .background(Kit.c.raised),
        content = content,
    )
}

@Composable
private fun Option(
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.tap(press = 0.99f, onClick = onClick) else Modifier)
            .padding(horizontal = Space.l, vertical = Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.l),
        content = content,
    )
}

@Composable
private fun RowScope.Label(
    title: String,
    sub: String,
) {
    Column(Modifier.weight(1f)) {
        T(title, style = Kit.t.strong)
        T(sub, style = Kit.t.sub, color = Kit.c.sub)
    }
}

@Composable
private fun RowScope.Choice(
    title: String,
    sub: String,
    on: Boolean,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(Radius.m))
            .background(if (on) Kit.c.line else Color.Transparent)
            .tap(press = 0.98f, onClick = onClick)
            .padding(start = Space.l, end = Space.l, top = Space.m, bottom = Space.l),
    ) {
        Box(
            Modifier
                .padding(bottom = Space.m)
                .size(16.dp)
                .clip(CircleShape)
                .background(if (on) Kit.c.text else Kit.c.faint),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(if (on) 6.dp else 13.dp).clip(CircleShape).background(if (on) Kit.c.line else Kit.c.raised))
        }
        T(title, style = Kit.t.strong)
        T(sub, style = Kit.t.sub, color = Kit.c.sub, lines = 2)
    }
}
