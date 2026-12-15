package gruvi.ui.kit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val WIDE = 1100.dp
private val SIDE = 320.dp

@Composable
fun Split(
    modifier: Modifier = Modifier,
    side: (@Composable (Modifier) -> Unit)?,
    main: @Composable BoxScope.(wide: Boolean) -> Unit,
) {
    BoxWithConstraints(modifier) {
        val wide = maxWidth >= WIDE
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxHeight()) { main(wide) }
            if (wide && side != null) side(Modifier.width(SIDE).fillMaxHeight().verticalScroll(rememberScrollState()))
        }
    }
}
