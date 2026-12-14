package gruvi.infra.media

import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService.LibraryParams
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import gruvi.event.Ctx.From
import gruvi.infra.R
import gruvi.lib.Playlist
import gruvi.util.soft
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@UnstableApi
class Tree(
    private val p: Parts,
    private val scope: CoroutineScope,
    private val label: (Int) -> String,
) : MediaLibrarySession.Callback {
    private var rev = 0

    override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
        val cmds =
            MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS
                .buildUpon()
                .add(RELOAD)
                .build()
        return MediaSession.ConnectionResult
            .AcceptedResultBuilder(session)
            .setAvailableSessionCommands(cmds)
            .build()
    }

    override fun onCustomCommand(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        command: SessionCommand,
        args: Bundle,
    ): ListenableFuture<SessionResult> {
        if (command.customAction !=
            RELOAD.customAction
        ) {
            return super.onCustomCommand(session, controller, command, args)
        }
        reload(session.player)
        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
    }

    private fun reload(pl: Player) {
        val item = pl.currentMediaItem ?: return
        val t = Items.track(item) ?: return
        val i = pl.currentMediaItemIndex
        val pos = pl.currentPosition
        p.line.reset(item.mediaId)
        pl.replaceMediaItem(i, Items.of(t, Items.from(item), ++rev, Items.ref(item)))
        pl.seekTo(i, pos)
        pl.prepare()
        pl.play()
    }

    override fun onPlaybackResumption(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        isForPlayback: Boolean,
    ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
        val s = Keep.load(p.kv) ?: return Futures.immediateFailedFuture(UnsupportedOperationException())
        return Futures.immediateFuture(MediaSession.MediaItemsWithStartPosition(s.items, s.at, s.ms))
    }

    override fun onAddMediaItems(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        items: MutableList<MediaItem>,
    ): ListenableFuture<MutableList<MediaItem>> = async { items.mapNotNull { fill(it) }.toMutableList() }

    private suspend fun fill(i: MediaItem): MediaItem? {
        Items.track(i)?.let {
            p.line.know(it)
            return Items.of(it, Items.from(i), ref = Items.ref(i))
        }
        val t = soft { p.line.track(i.mediaId) } ?: return null
        return Items.of(t, From.Auto)
    }

    override fun onGetLibraryRoot(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<MediaItem>> =
        Futures.immediateFuture(
            LibraryResult.ofItem(Items.folder(ROOT, "gruvi"), params),
        )

    override fun onGetChildren(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        parentId: String,
        page: Int,
        pageSize: Int,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> =
        async { LibraryResult.ofItemList(ImmutableList.copyOf(children(parentId)), params) }

    override fun onGetItem(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        mediaId: String,
    ): ListenableFuture<LibraryResult<MediaItem>> =
        async {
            soft { p.line.track(mediaId) }?.let { LibraryResult.ofItem(Items.of(it, From.Auto), null) }
                ?: LibraryResult.ofError(SessionResult.RESULT_ERROR_BAD_VALUE)
        }

    private suspend fun children(id: String): List<MediaItem> =
        when {
            id == ROOT ->
                listOf(
                    Items.folder(LIKES, label(R.string.likes)),
                    Items.folder(RECENT, label(R.string.recent)),
                    Items.folder(LISTS, label(R.string.lists)),
                )
            id == LIKES ->
                p.lib
                    .likes()
                    .first()
                    .map { Items.of(it, From.Likes) }
            id == RECENT ->
                p.lib
                    .recent()
                    .first()
                    .map { Items.of(it, From.Recent) }
            id == LISTS ->
                p.lib
                    .lists()
                    .first()
                    .map { Items.folder(LIST + it.id.v, it.name) }
            id.startsWith(LIST) ->
                id
                    .removePrefix(LIST)
                    .toLongOrNull()
                    ?.let { p.lib.list(Playlist.Id(it)).first() }
                    .orEmpty()
                    .map { Items.of(it, From.Playlist) }
            else -> emptyList()
        }

    private fun <T> async(block: suspend () -> T): ListenableFuture<T> {
        val f = SettableFuture.create<T>()
        scope.launch { runCatching { block() }.fold(f::set, f::setException) }
        return f
    }

    companion object {
        val RELOAD = SessionCommand("gruvi.reload", Bundle.EMPTY)
        private const val ROOT = "root"
        private const val LIKES = "likes"
        private const val RECENT = "recent"
        private const val LISTS = "lists"
        private const val LIST = "list:"
    }
}
