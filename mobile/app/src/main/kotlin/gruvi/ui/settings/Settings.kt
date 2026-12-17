package gruvi.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import gruvi.app.BuildConfig
import gruvi.app.R
import gruvi.jvm.disk.Usage
import gruvi.play.Fade
import gruvi.source.Tier
import gruvi.ui.Key
import gruvi.ui.LocalGraph
import gruvi.ui.LocalNav
import gruvi.ui.common.Top
import gruvi.ui.common.bytes
import gruvi.ui.kit.Flip
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Logo
import gruvi.ui.kit.Pad
import gruvi.ui.kit.Pill
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Rule
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val round = RoundedCornerShape(Radius.l)

@UnstableApi
@Composable
fun Settings() {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Pad) {
        item { Top(stringResource(R.string.settings)) }
        item { Update() }
        item {
            Section(R.string.audio) {
                Quality()
                Even()
                Fader()
                Tuner()
            }
        }
        item {
            Section(R.string.storage) {
                Cell()
                Store()
            }
        }
        item { Section(R.string.backup) { Safe() } }
        item { Section(R.string.about) { About() } }
    }
}

@Composable
private fun Section(
    title: Int,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = Space.l, end = Space.l, top = Space.xl),
        verticalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        T(stringResource(title), style = Kit.t.head.copy(fontWeight = FontWeight.Bold))
        content()
    }
}

@UnstableApi
@Composable
private fun Quality() {
    val g = LocalGraph.current
    val tier by g.settings.tier.collectAsState()
    val now = tier.on(g.net.metered())
    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        Choice(Tier.Eco, 1, R.string.eco_sub, tier, now)
        Choice(Tier.Auto, 2, R.string.auto_sub, tier, now)
        Choice(Tier.Max, 3, R.string.max_sub, tier, now)
        T(stringResource(R.string.quality_sub), Modifier.padding(horizontal = Space.xs), style = Kit.t.sub, color = Kit.c.faint)
    }
}

@Composable
private fun Even() {
    val g = LocalGraph.current
    val on by g.settings.level.collectAsState()
    Toggle(R.string.level, R.string.level_sub, on) { g.settings.level(!on) }
}

@Composable
private fun Cell() {
    val g = LocalGraph.current
    val on by g.settings.cell.collectAsState()
    Toggle(R.string.cell, R.string.cell_sub, on) { g.settings.cell(!on) }
}

@Composable
private fun Toggle(
    title: Int,
    sub: Int,
    on: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(round)
            .background(Kit.c.raised)
            .tap(press = 0.98f, onClick = onClick)
            .padding(Space.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            T(stringResource(title), style = Kit.t.strong)
            T(stringResource(sub), style = Kit.t.sub, color = Kit.c.sub)
        }
        Flip(on)
    }
}

@Composable
private fun Fader() {
    val g = LocalGraph.current
    val secs by g.settings.fade.collectAsState()
    val off = stringResource(R.string.fade_off)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(round)
            .background(Kit.c.raised)
            .padding(Space.l),
        verticalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            T(stringResource(R.string.fade), style = Kit.t.strong)
            T(stringResource(R.string.fade_sub), style = Kit.t.sub, color = Kit.c.sub)
        }
        Pill(Fade.steps.map { it to if (it == 0) off else "$it s" }, secs, g.settings::fade)
    }
}

@UnstableApi
@Composable
private fun Tuner() {
    val g = LocalGraph.current
    val nav = LocalNav.current
    val now by g.parts.out.collectAsState()
    val outs by g.settings.eq.collectAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(round)
            .background(Kit.c.raised)
            .tap(press = 0.98f) { nav.go(Key.Eq) }
            .padding(Space.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            T(stringResource(R.string.eq), style = Kit.t.strong)
            T(stringResource(label(now)) + " · " + stringResource(label(outs.of(now).preset)), style = Kit.t.sub, color = Kit.c.sub)
        }
        Glyph(Icons.Right, size = 18.dp, tint = Kit.c.faint)
    }
}

@UnstableApi
@Composable
private fun Choice(
    t: Tier,
    level: Int,
    sub: Int,
    tier: Tier,
    now: Tier,
) {
    val g = LocalGraph.current
    val on = t == tier
    Column(
        Modifier
            .fillMaxWidth()
            .clip(round)
            .background(if (on) Kit.c.line else Kit.c.raised)
            .then(if (on) Modifier.border(1.5.dp, Kit.c.text, round) else Modifier)
            .tap(press = 0.98f) { g.settings.tier(t) }
            .padding(Space.l),
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        Row(Modifier.fillMaxWidth().padding(bottom = Space.s), verticalAlignment = Alignment.Bottom) {
            Bars(level)
            Spacer(Modifier.weight(1f))
            if (on && t == Tier.Auto) T(stringResource(R.string.now_tier, now.name), style = Kit.t.tiny)
        }
        T(t.name, style = Kit.t.head.copy(fontWeight = FontWeight.Bold))
        T(stringResource(sub), style = Kit.t.sub, color = Kit.c.sub)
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

@UnstableApi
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
        T(stringResource(R.string.cache_note), style = Kit.t.sub, color = Kit.c.faint)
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
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        parts.forEach { (n, c, label) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(c))
                T(stringResource(label), Modifier.weight(1f), style = Kit.t.sub, color = Kit.c.sub)
                T(bytes(n), style = Kit.t.sub, color = Kit.c.sub)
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
    Column(Modifier.fillMaxWidth().clip(round).background(Kit.c.raised)) {
        Row(
            Modifier.fillMaxWidth().padding(Space.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            Logo(48.dp)
            Column(Modifier.weight(1f)) {
                T(stringResource(R.string.version, BuildConfig.VERSION_NAME), style = Kit.t.head.copy(fontWeight = FontWeight.ExtraBold))
                T(stringResource(R.string.about_sub), style = Kit.t.sub, color = Kit.c.sub)
            }
        }
        mine?.let { r ->
            Rule()
            Entry(Icons.Smart, stringResource(R.string.news_open), stringResource(R.string.update_name, g.updater.now.toString())) {
                sheets.open { News(r) }
            }
        }
        Rule()
        Entry(Icons.Pulse, stringResource(R.string.diag), stringResource(R.string.diag_sub)) { nav.go(Key.Diag) }
    }
}

@Composable
private fun Entry(
    icon: ImageVector,
    title: String,
    sub: String,
    go: () -> Unit,
) = Row(
    Modifier
        .fillMaxWidth()
        .tap(press = 0.99f, onClick = go)
        .padding(horizontal = Space.l, vertical = Space.m),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(Space.l),
) {
    Box(Modifier.size(36.dp).clip(RoundedCornerShape(Radius.m)).background(Kit.c.line), contentAlignment = Alignment.Center) {
        Glyph(icon, size = 18.dp)
    }
    Column(Modifier.weight(1f)) {
        T(title, style = Kit.t.strong)
        T(sub, style = Kit.t.sub, color = Kit.c.sub)
    }
    Glyph(Icons.Right, size = 18.dp, tint = Kit.c.faint)
}
