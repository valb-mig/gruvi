package gruvi.ui.widget

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionSendBroadcast
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.unit.ColorProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaButtonReceiver
import gruvi.app.App
import gruvi.app.Main
import gruvi.app.R
import gruvi.ui.kit.Kit

const val FULL = "gruvi.full"

@UnstableApi
abstract class Widget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val g = (context.applicationContext as App).graph
        val first = snap(context)
        provideContent {
            val r by g.rev.collectAsState()
            val s by produceState(first, r) { value = snap(context) }
            Body(context, s)
        }
    }

    @Composable
    abstract fun Body(
        ctx: Context,
        s: Snap,
    )
}

@Composable
fun Frame(
    ctx: Context,
    s: Snap,
    content: @Composable RowScope.() -> Unit,
) {
    Box(
        GlanceModifier
            .fillMaxSize()
            .cornerRadius(26.dp)
            .background(ColorProvider(Kit.c.surface))
            .clickable(open(ctx, s.track != null)),
    ) {
        s.tone?.let { Image(ImageProvider(it), null, GlanceModifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
        Row(GlanceModifier.fillMaxSize().padding(10.dp), verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

@Composable
fun Cover(s: Snap) {
    val m = GlanceModifier.size(64.dp).cornerRadius(16.dp)
    s.cover?.let { Image(ImageProvider(it), null, m, contentScale = ContentScale.Crop) }
        ?: Box(m.background(ColorProvider(Kit.c.raised))) {}
}

@Composable
fun Toggle(
    ctx: Context,
    s: Snap,
    size: Dp,
) {
    val act = if (s.track ==
        null
    ) {
        open(ctx, false)
    } else {
        key(ctx, if (s.playing) KeyEvent.KEYCODE_MEDIA_PAUSE else KeyEvent.KEYCODE_MEDIA_PLAY)
    }
    Box(
        GlanceModifier.size(size).cornerRadius(size / 2).background(ColorProvider(Kit.c.text)).clickable(act),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(if (s.playing) R.drawable.widget_pause else R.drawable.widget_play, Kit.c.bg)
    }
}

@Composable
fun Key(
    icon: Int,
    action: Action,
) {
    Box(GlanceModifier.size(34.dp, 40.dp).clickable(action), contentAlignment = Alignment.Center) {
        Glyph(icon, Kit.c.text)
    }
}

@Composable
private fun Glyph(
    icon: Int,
    tint: Color,
) {
    Image(ImageProvider(icon), null, GlanceModifier.size(22.dp), colorFilter = ColorFilter.tint(ColorProvider(tint)))
}

@UnstableApi
fun key(
    ctx: Context,
    code: Int,
): Action =
    actionSendBroadcast(
        Intent(Intent.ACTION_MEDIA_BUTTON)
            .setComponent(ComponentName(ctx, MediaButtonReceiver::class.java))
            .setData(Uri.parse("gruvi://key/$code"))
            .putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(KeyEvent.ACTION_DOWN, code)),
    )

private fun open(
    ctx: Context,
    full: Boolean,
): Action =
    actionStartActivity(
        Intent(ctx, Main::class.java)
            .setAction(Intent.ACTION_MAIN)
            .setData(Uri.parse("gruvi://open/$full"))
            .putExtra(FULL, full)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
