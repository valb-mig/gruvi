package gruvi.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.media3.common.util.UnstableApi
import gruvi.tv.ui.LocalGraph
import gruvi.tv.ui.Root
import gruvi.tv.ui.kit.Theme

@UnstableApi
class Main : ComponentActivity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val g = (application as App).graph
        g.deck.connect()
        setContent {
            Theme {
                CompositionLocalProvider(LocalGraph provides g) { Root() }
            }
        }
    }
}
