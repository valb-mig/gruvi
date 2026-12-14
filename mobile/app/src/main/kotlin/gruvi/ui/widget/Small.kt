package gruvi.ui.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.layout.Spacer
import androidx.glance.layout.width
import androidx.media3.common.util.UnstableApi

@UnstableApi
class Small : Widget() {
    @Composable
    override fun Body(
        ctx: Context,
        s: Snap,
    ) {
        Frame(ctx, s) {
            Cover(s)
            Spacer(GlanceModifier.defaultWeight())
            Toggle(ctx, s, 52.dp)
            Spacer(GlanceModifier.width(6.dp))
        }
    }

    class Box : GlanceAppWidgetReceiver() {
        override val glanceAppWidget = Small()
    }
}
