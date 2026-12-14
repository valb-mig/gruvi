package gruvi.infra.media

import android.app.PendingIntent
import android.content.Intent
import android.media.AudioManager
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import gruvi.infra.Host
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.map

@UnstableApi
class Service : MediaLibraryService() {
    private val scope = MainScope()
    private var session: MediaLibrarySession? = null
    private var diary: Diary? = null
    private var eq: Eq? = null

    override fun onCreate() {
        super.onCreate()
        val p = (application as Host).parts
        val attrs =
            AudioAttributes
                .Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()
        val sid = getSystemService(AudioManager::class.java).generateAudioSessionId()
        val player = Duo(exo(p, attrs, true, sid), exo(p, attrs, false, sid), attrs, p.settings.fade, p.curve.map { !it.flat }, scope)
        Watch(player, p, scope).attach()
        diary = Diary(player, p).also { it.attach() }
        Endless(player, p, scope).attach()
        Gain(player, p, p.curve, scope).attach()
        eq = Eq(this, sid, p.curve, scope).also { it.attach() }
        Keep(player, p.kv) { (application as Host).wall() }.attach()
        session =
            MediaLibrarySession
                .Builder(this, player, Tree(p, scope, ::getString))
                .apply { launcher()?.let(::setSessionActivity) }
                .build()
    }

    private fun exo(
        p: Parts,
        attrs: AudioAttributes,
        focus: Boolean,
        sid: Int,
    ): ExoPlayer =
        ExoPlayer
            .Builder(this)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(
                    Feed.source(p.ok, p.line, p.cache, p.vault),
                ).setLoadErrorHandlingPolicy(Feed.policy),
            ).setAudioAttributes(attrs, focus)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .experimentalSetDynamicSchedulingEnabled(true)
            .setLoadControl(
                DefaultLoadControl
                    .Builder()
                    .setBufferDurationsMs(30_000, 120_000, 1_500, 3_000)
                    .build(),
            ).build()
            .also { it.audioSessionId = sid }

    override fun onGetSession(info: MediaSession.ControllerInfo): MediaLibrarySession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val pl = session?.player
        if (pl == null || !pl.playWhenReady || pl.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        diary?.close()
        eq?.close()
        session?.run {
            player.release()
            release()
        }
        session = null
        scope.cancel()
        super.onDestroy()
    }

    private fun launcher(): PendingIntent? =
        packageManager.getLaunchIntentForPackage(packageName)?.let {
            PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
}
