package gruvi.ui.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.media3.common.util.UnstableApi
import gruvi.app.App
import gruvi.infra.media.Keep
import kotlinx.coroutines.flow.first

@UnstableApi
class Love : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val app = context.applicationContext as App
        val g = app.graph
        val t = Keep.now(g.kv)?.track ?: return
        val on = !g.lib.liked(t.id).first()
        g.lib.like(t, on)
        g.tracker.like(t, on)
        app.wall()
    }
}
