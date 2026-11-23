package gruvi.infra.media

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import gruvi.event.Ctx.From
import gruvi.infra.codec.json
import gruvi.infra.codec.track
import gruvi.infra.yt.Thumb
import gruvi.track.Track

object Items {
    const val SCHEME = "gruvi"

    fun uri(id: String, rev: Int = 0): Uri = Uri.parse("$SCHEME://t/$id" + if (rev > 0) "?r=$rev" else "")

    fun of(t: Track, from: From, rev: Int = 0, ref: String? = null): MediaItem =
        MediaItem
            .Builder()
            .setMediaId(t.id.v)
            .setUri(uri(t.id.v, rev))
            .setMediaMetadata(meta(t, from, ref))
            .build()

    fun meta(t: Track, from: From, ref: String? = null): MediaMetadata =
        MediaMetadata
            .Builder()
            .setTitle(t.title)
            .setArtist(t.by)
            .setAlbumTitle(t.album?.title)
            .setArtworkUri(t.art?.let { Uri.parse(Thumb.at(it.url, 320)) })
            .setDurationMs(t.ms)
            .setIsPlayable(true)
            .setIsBrowsable(false)
            .setExtras(
                Bundle().apply {
                    putString(TRACK, t.json())
                    putString(FROM, from.name)
                    ref?.let { putString(REF, it) }
                },
            ).build()

    fun folder(id: String, title: String): MediaItem =
        MediaItem
            .Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata
                    .Builder()
                    .setTitle(title)
                    .setIsPlayable(false)
                    .setIsBrowsable(true)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                    .build(),
            ).build()

    fun track(i: MediaItem?): Track? = i?.mediaMetadata?.extras?.getString(TRACK)?.let(::track)

    fun from(i: MediaItem?): From =
        i?.mediaMetadata?.extras?.getString(FROM)?.let { runCatching { From.valueOf(it) }.getOrNull() } ?: From.Other

    fun ref(i: MediaItem?): String? = i?.mediaMetadata?.extras?.getString(REF)

    fun id(u: Uri): String? = u.takeIf { it.scheme == SCHEME }?.lastPathSegment

    private const val TRACK = "gruvi.track"
    private const val FROM = "gruvi.from"
    private const val REF = "gruvi.ref"
}
