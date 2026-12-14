package gruvi.ui.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.media3.common.util.UnstableApi

@UnstableApi
object Wall {
    suspend fun paint(ctx: Context) {
        Wide().updateAll(ctx)
        Small().updateAll(ctx)
    }
}
