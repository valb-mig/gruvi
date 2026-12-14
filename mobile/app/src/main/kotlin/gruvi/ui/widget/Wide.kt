package gruvi.ui.widget

import android.content.Context
import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.media3.common.util.UnstableApi
import gruvi.app.R
import gruvi.ui.kit.Kit

@UnstableApi
class Wide : Widget() {
    @Composable
    override fun Body(
        ctx: Context,
        s: Snap,
    ) {
        Frame(ctx, s) {
            Cover(s)
            Spacer(GlanceModifier.width(12.dp))
            Column(GlanceModifier.defaultWeight()) {
                Text(
                    s.track?.title ?: ctx.getString(R.string.widget_idle),
                    maxLines = 1,
                    style = TextStyle(color = ColorProvider(Kit.c.text), fontSize = 15.sp, fontWeight = FontWeight.Medium),
                )
                s.track?.by?.let {
                    Text(it, maxLines = 1, style = TextStyle(color = ColorProvider(Kit.c.sub), fontSize = 13.sp))
                }
            }
            Key(R.drawable.widget_prev, key(ctx, KeyEvent.KEYCODE_MEDIA_PREVIOUS))
            Toggle(ctx, s, 44.dp)
            Key(R.drawable.widget_next, key(ctx, KeyEvent.KEYCODE_MEDIA_NEXT))
            if (s.track !=
                null
            ) {
                Key(if (s.liked) R.drawable.widget_heart_on else R.drawable.widget_heart, actionRunCallback<Love>(actionParametersOf()))
            }
        }
    }

    class Box : GlanceAppWidgetReceiver() {
        override val glanceAppWidget = Wide()
    }
}
