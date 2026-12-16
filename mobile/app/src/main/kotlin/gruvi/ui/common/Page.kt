package gruvi.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import gruvi.app.R
import gruvi.ui.Key
import gruvi.ui.LocalNav
import gruvi.ui.kit.Action
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Empty
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.Space
import gruvi.ui.kit.T

@Composable
fun Top(
    title: String? = null,
    back: Boolean = true,
    trail: (@Composable RowScope.() -> Unit)? = null,
) {
    val nav = LocalNav.current
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = Space.s, vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (back) Btn(Icons.Back, nav::back)
        if (title != null) {
            T(title, Modifier.weight(1f).padding(horizontal = Space.s), style = Kit.t.head)
        } else {
            Spacer(Modifier.weight(1f))
        }
        trail?.invoke(this)
    }
}

@Composable
fun Hero(
    title: String,
    sub: String?,
    modifier: Modifier = Modifier,
    style: TextStyle = Kit.t.big,
) {
    Column(modifier.padding(horizontal = Space.l, vertical = Space.s)) {
        T(title, style = style, lines = 2)
        sub?.let { T(it, style = Kit.t.sub, color = Kit.c.sub) }
    }
}

@Composable
fun Plays(
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier.padding(horizontal = Space.l, vertical = Space.m),
    extra: (@Composable RowScope.() -> Unit)? = null,
) {
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        verticalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Action(stringResource(R.string.play), onPlay, icon = Icons.PlayFill, main = true)
        Action(stringResource(R.string.shuffle), onShuffle, icon = Icons.Shuffle)
        extra?.invoke(this)
    }
}

@Composable
fun Oops(e: Throwable, retry: (() -> Unit)? = null) {
    Empty(Icons.Offline, stringResource(R.string.oops), e.message ?: e::class.simpleName.orEmpty()) {
        retry?.let { Action(stringResource(R.string.retry), it) }
    }
}

@Composable
fun Find(main: Boolean = true) {
    val nav = LocalNav.current
    Action(stringResource(R.string.search_cta), { nav.go(Key.Search) }, icon = Icons.Search, main = main)
}
