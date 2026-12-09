package gruvi.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.media3.common.util.UnstableApi
import gruvi.ui.LocalGraph
import gruvi.ui.Root
import gruvi.ui.kit.Theme
import gruvi.ui.share.open
import gruvi.ui.share.text
import kotlinx.coroutines.launch

@UnstableApi
class Main : ComponentActivity() {
    override fun onCreate(state: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(state)
        val g = (application as App).graph
        g.deck.connect()
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        if (state == null) take(intent)
        setContent {
            Theme {
                CompositionLocalProvider(LocalGraph provides g) { Root() }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        take(intent)
    }

    private fun take(i: Intent) {
        val view = i.action == Intent.ACTION_VIEW
        if (!view && i.action != Intent.ACTION_SEND) return
        val g = (application as App).graph
        g.bg.launch { g.open(applicationContext, if (view) i.data?.let { text(it) } else i.getStringExtra(Intent.EXTRA_TEXT)) }
    }
}
