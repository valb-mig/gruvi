package gruvi.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import gruvi.app.Build
import gruvi.infra.os.Dirs
import gruvi.jvm.disk.Usage
import gruvi.play.Fade
import gruvi.source.Tier
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.LocalShell
import gruvi.ui.common.bytes
import gruvi.ui.kit.Action
import gruvi.ui.kit.Field
import gruvi.ui.kit.Flip
import gruvi.ui.kit.Ghost
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Pill
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Rule
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.logo
import gruvi.ui.kit.tap
import gruvi.ui.mix.Dial
import gruvi.ui.res.R
import gruvi.ui.res.about
import gruvi.ui.res.about_sub
import gruvi.ui.res.audio
import gruvi.ui.res.audio_sub
import gruvi.ui.res.auto_sub
import gruvi.ui.res.backup
import gruvi.ui.res.backup_sub
import gruvi.ui.res.cache_note
import gruvi.ui.res.cache_of
import gruvi.ui.res.covers
import gruvi.ui.res.diag
import gruvi.ui.res.discord
import gruvi.ui.res.discord_sub
import gruvi.ui.res.eco_sub
import gruvi.ui.res.fade
import gruvi.ui.res.fade_off
import gruvi.ui.res.fade_sub
import gruvi.ui.res.guest
import gruvi.ui.res.guest_sub
import gruvi.ui.res.here
import gruvi.ui.res.intake
import gruvi.ui.res.intake_sub
import gruvi.ui.res.level
import gruvi.ui.res.level_sub
import gruvi.ui.res.max_sub
import gruvi.ui.res.my_name
import gruvi.ui.res.my_name_sub
import gruvi.ui.res.my_taste
import gruvi.ui.res.my_taste_sub
import gruvi.ui.res.news_open
import gruvi.ui.res.now_tier
import gruvi.ui.res.open
import gruvi.ui.res.open_file
import gruvi.ui.res.open_folder
import gruvi.ui.res.paste_link
import gruvi.ui.res.picks
import gruvi.ui.res.played
import gruvi.ui.res.quality_sub
import gruvi.ui.res.saved
import gruvi.ui.res.settings
import gruvi.ui.res.sharing
import gruvi.ui.res.storage
import gruvi.ui.res.version
import gruvi.ui.share.mine
import gruvi.ui.share.pick
import gruvi.ui.share.receive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import gruvi.ui.kit.Option as SheetOption

private enum class Part(
    val icon: ImageVector,
    val label: StringResource,
) {
    Audio(Icons.Volume, R.string.audio),
    Picks(Icons.Wave, R.string.picks),
    Share(Icons.Share, R.string.sharing),
    Store(Icons.Folder, R.string.storage),
    Safe(Icons.History, R.string.backup),
    About(Icons.Pulse, R.string.about),
}

private val round = RoundedCornerShape(Radius.l)

@Composable
fun Settings() {
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val on by remember {
        derivedStateOf {
            if (state.canScrollForward) Part.entries[state.firstVisibleItemIndex.coerceIn(Part.entries.indices)] else Part.About
        }
    }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(48.dp, Alignment.CenterHorizontally)) {
        Column(Modifier.width(220.dp).padding(top = Space.xxl), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            T(stringResource(R.string.settings), Modifier.padding(start = Space.s, bottom = Space.xl), style = Kit.t.big)
            Part.entries.forEach { p -> Entry(p, p == on) { scope.launch { state.animateScrollToItem(p.ordinal) } } }
        }
        LazyColumn(Modifier.widthIn(max = 720.dp).fillMaxHeight(), state, contentPadding = Pad) {
            item {
                Column {
                    Update()
                    Section(R.string.audio, stringResource(R.string.audio_sub)) {
                        Quality()
                        Even()
                        Fader()
                        Tuner()
                    }
                }
            }
            item { Section(R.string.picks, null) { Dial(Modifier.fillMaxWidth()) } }
            item { Section(R.string.sharing, null) { Share() } }
            item { Section(R.string.storage, null) { Store() } }
            item { Section(R.string.backup, stringResource(R.string.backup_sub)) { Safe() } }
            item { Section(R.string.about, null) { About() } }
        }
    }
}

@Composable
private fun Entry(
    p: Part,
    on: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(Radius.m))
            .background(if (on) Kit.c.raised else Color.Transparent)
            .tap(press = 0.98f, onClick = onClick)
            .padding(horizontal = Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Glyph(p.icon, size = 18.dp, tint = if (on) Kit.c.text else Kit.c.sub)
        T(stringResource(p.label), style = Kit.t.strong.copy(fontWeight = FontWeight.SemiBold), color = if (on) Kit.c.text else Kit.c.sub)
    }
}

@Composable
private fun Section(
    title: StringResource,
    sub: String?,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 58.dp), verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Column(Modifier.padding(horizontal = Space.s)) {
            T(stringResource(title), style = Kit.t.head.copy(fontWeight = FontWeight.Bold))
            sub?.let { T(it, style = Kit.t.sub, color = Kit.c.sub) }
        }
        content()
    }
}

@Composable
private fun Quality() {
    val g = LocalGraph.current
    val tier by g.settings.tier.collectAsState()
    val now = tier.on(g.net.metered())
    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            Choice(Tier.Eco, 1, stringResource(R.string.eco_sub), tier, now)
            Choice(Tier.Auto, 2, stringResource(R.string.auto_sub), tier, now)
            Choice(Tier.Max, 3, stringResource(R.string.max_sub), tier, now)
        }
        T(stringResource(R.string.quality_sub), Modifier.padding(horizontal = Space.xs), style = Kit.t.sub, color = Kit.c.faint)
    }
}

@Composable
private fun Even() {
    val g = LocalGraph.current
    val on by g.settings.level.collectAsState()
    Rows {
        Item(stringResource(R.string.level), stringResource(R.string.level_sub), { g.settings.level(!on) }, trail = { Flip(on) })
    }
}

@Composable
private fun Fader() {
    val g = LocalGraph.current
    val secs by g.settings.fade.collectAsState()
    val off = stringResource(R.string.fade_off)
    Rows {
        Item(stringResource(R.string.fade), stringResource(R.string.fade_sub), trail = {
            Pill(Fade.steps.map { it to if (it == 0) off else "$it s" }, secs, g.settings::fade)
        })
    }
}

@Composable
private fun RowScope.Choice(
    t: Tier,
    level: Int,
    sub: String,
    tier: Tier,
    now: Tier,
) {
    val g = LocalGraph.current
    val on = t == tier
    Column(
        Modifier
            .weight(1f)
            .clip(round)
            .background(if (on) Kit.c.line else Kit.c.raised)
            .then(if (on) Modifier.border(1.5.dp, Kit.c.text, round) else Modifier)
            .tap(press = 0.98f, shape = round) { g.settings.tier(t) }
            .padding(Space.l),
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        Row(Modifier.fillMaxWidth().padding(bottom = Space.s), verticalAlignment = Alignment.Bottom) {
            Bars(level)
            Spacer(Modifier.weight(1f))
            if (on && t == Tier.Auto) T(stringResource(R.string.now_tier, now.name), style = Kit.t.tiny)
        }
        T(t.name, style = Kit.t.head.copy(fontWeight = FontWeight.Bold))
        T(sub, style = Kit.t.sub, color = Kit.c.sub, lines = 2)
    }
}

@Composable
private fun Bars(level: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
        repeat(3) { i ->
            Box(
                Modifier
                    .size(6.dp, (6 * (i + 1)).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (i < level) Kit.c.text else Kit.c.faint),
            )
        }
    }
}

@Composable
internal fun Rows(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(round).background(Kit.c.raised), content = content)
}

@Composable
internal fun Item(
    title: String,
    sub: String,
    onClick: (() -> Unit)? = null,
    lead: (@Composable () -> Unit)? = null,
    trail: @Composable RowScope.(Boolean) -> Unit = {},
) {
    val hover = remember { MutableInteractionSource() }
    val over by hover.collectIsHoveredAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .hoverable(hover)
            .then(if (onClick != null) Modifier.tap(press = 0.99f, onClick = onClick) else Modifier)
            .padding(horizontal = Space.l, vertical = Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        lead?.invoke()
        Column(Modifier.weight(1f)) {
            T(title, style = Kit.t.strong)
            T(sub, style = Kit.t.sub, color = Kit.c.sub, lines = 2)
        }
        trail(over)
    }
}

@Composable
private fun Lead(icon: ImageVector) {
    Box(Modifier.size(36.dp).clip(RoundedCornerShape(Radius.m)).background(Kit.c.line), contentAlignment = Alignment.Center) {
        Glyph(icon, size = 18.dp)
    }
}

@Composable
private fun Share() {
    val g = LocalGraph.current
    val shell = LocalShell.current
    val sheets = LocalSheets.current
    val guests by g.book.all().collectAsState()
    val shown by g.presence.on.collectAsState()
    var me by remember { mutableStateOf(g.me) }
    val more = @Composable { Glyph(Icons.Right, size = 18.dp, tint = Kit.c.faint) }
    Rows {
        Item(stringResource(R.string.my_name), stringResource(R.string.my_name_sub)) {
            Field(
                me,
                {
                    me = it
                    g.me = it
                },
                "",
                Modifier.width(220.dp),
                icon = false,
            )
        }
        if (g.presence.ready) {
            Rule()
            Item(stringResource(R.string.discord), stringResource(R.string.discord_sub), { g.presence.on(!shown) }, trail = { Flip(shown) })
        }
        Rule()
        Item(stringResource(R.string.my_taste), stringResource(R.string.my_taste_sub), mine(), { Lead(Icons.Share) }) { more() }
        Rule()
        Item(
            stringResource(R.string.intake),
            stringResource(R.string.intake_sub),
            { sheets.open { Intake { t -> g.bg.launch { receive(g, shell, t) } } } },
            { Lead(Icons.File) },
        ) { more() }
        guests.forEach { u ->
            Rule()
            Item(stringResource(R.string.guest, u.name), stringResource(R.string.guest_sub), lead = { Initial(u.name) }) { over ->
                Ghost(Icons.Close, { g.forget(u.name) }, Modifier.alpha(if (over) 1f else 0f))
            }
        }
    }
}

@Composable
private fun Initial(name: String) {
    Box(Modifier.size(36.dp).clip(CircleShape).background(Kit.c.line), contentAlignment = Alignment.Center) {
        T(name.take(1).uppercase(), style = Kit.t.strong.copy(fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun Store() {
    val g = LocalGraph.current
    val d by produceState<Usage?>(null) { value = withContext(Dispatchers.IO) { g.usage() } }
    Column(
        Modifier.fillMaxWidth().clip(round).background(Kit.c.raised).padding(Space.l),
        verticalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            T(stringResource(R.string.here), Modifier.weight(1f), style = Kit.t.strong)
            d?.let { T(stringResource(R.string.cache_of, bytes(it.audio + it.art), bytes(it.cap)), style = Kit.t.sub, color = Kit.c.sub) }
        }
        d?.let { Meter(it) }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            T(stringResource(R.string.cache_note), Modifier.weight(1f), style = Kit.t.sub, color = Kit.c.faint, lines = 2)
            Action(stringResource(R.string.open_folder), { Dirs.open(Dirs.cache) }, icon = Icons.Folder)
        }
    }
}

@Composable
private fun Meter(d: Usage) {
    val parts =
        listOf(
            Triple(d.audio, Kit.c.text, R.string.played),
            Triple(d.art, Kit.c.sub, R.string.covers),
            Triple(d.saved, Kit.c.faint, R.string.saved),
        )
    val total = maxOf(d.cap, d.audio + d.art + d.saved).toFloat()
    Row(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Kit.c.line), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        parts.forEach { (n, c, _) -> if (n > 0) Box(Modifier.weight(n / total).fillMaxHeight().background(c)) }
        val rest = total - parts.sumOf { it.first }
        if (rest > 0) Spacer(Modifier.weight(rest / total))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Space.l)) {
        parts.forEach { (n, c, label) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(c))
                T("${stringResource(label)} · ${bytes(n)}", style = Kit.t.sub, color = Kit.c.sub)
            }
        }
    }
}

@Composable
private fun About() {
    val nav = LocalNav.current
    val g = LocalGraph.current
    val sheets = LocalSheets.current
    val mine by g.updater.mine.collectAsState()
    Row(
        Modifier.fillMaxWidth().clip(round).background(Kit.c.raised).padding(Space.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        Image(logo, null, Modifier.size(56.dp).clip(RoundedCornerShape(13.dp)))
        Column(Modifier.weight(1f)) {
            T(stringResource(R.string.version, Build.VERSION), style = Kit.t.head.copy(fontWeight = FontWeight.ExtraBold))
            T(stringResource(R.string.about_sub), style = Kit.t.sub, color = Kit.c.sub)
        }
        mine?.let { r -> Action(stringResource(R.string.news_open), { sheets.open { News(r) } }, icon = Icons.Smart) }
        Action(stringResource(R.string.diag), { nav.go(Key.Diag) }, icon = Icons.Pulse)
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
