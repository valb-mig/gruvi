package gruvi.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import gruvi.infra.os.Install
import gruvi.ui.LocalGraph
import gruvi.ui.kit.Action
import gruvi.ui.kit.Glyph
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.logo
import gruvi.ui.kit.tap
import gruvi.ui.res.R
import gruvi.ui.res.close
import gruvi.ui.res.news_fixed
import gruvi.ui.res.news_from
import gruvi.ui.res.news_label
import gruvi.ui.res.news_new
import gruvi.ui.res.news_page
import gruvi.ui.res.update_name
import gruvi.update.Release
import org.jetbrains.compose.resources.stringResource

@Composable
fun News(r: Release) {
    val g = LocalGraph.current
    val sheets = LocalSheets.current
    val was = g.updater.was?.takeIf { it < g.updater.now }
    Column(Modifier.padding(horizontal = Space.xl, vertical = Space.l), verticalArrangement = Arrangement.spacedBy(Space.xl)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.l)) {
            Image(logo, null, Modifier.size(64.dp).clip(RoundedCornerShape(15.dp)))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                T(stringResource(R.string.news_label), style = Kit.t.sub.copy(fontWeight = FontWeight.SemiBold), color = Kit.c.sub)
                T(stringResource(R.string.update_name, g.updater.now.toString()), style = Kit.t.big.copy(fontWeight = FontWeight.ExtraBold))
                was?.let { T(stringResource(R.string.news_from, it.toString()), style = Kit.t.sub, color = Kit.c.faint) }
            }
        }
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Space.xl),
        ) {
            Group(stringResource(R.string.news_new), r.notes.new)
            Group(stringResource(R.string.news_fixed), r.notes.fixed)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            Row(Modifier.weight(1f)) {
                Row(
                    Modifier.tap(lit = false) { Install.page(r.page) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    T(stringResource(R.string.news_page), style = Kit.t.sub, color = Kit.c.faint)
                    Glyph(Icons.Rise, size = 14.dp, tint = Kit.c.faint)
                }
            }
            Action(stringResource(R.string.close), { sheets.close() }, main = true)
        }
    }
}

@Composable
private fun Group(
    name: String,
    items: List<String>,
) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        T(name, style = Kit.t.sub.copy(fontWeight = FontWeight.SemiBold), color = Kit.c.sub)
        items.forEach { Item(it) }
    }
}

@Composable
private fun Item(text: String) =
    Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        Box(Modifier.padding(top = 8.dp).size(5.dp).clip(CircleShape).background(Kit.c.faint))
        T(text, style = Kit.t.body, lines = 4)
    }
