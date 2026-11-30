package gruvi.infra.db

import gruvi.event.Event
import gruvi.jvm.codec.artists
import gruvi.jvm.codec.json
import gruvi.track.Album
import gruvi.track.Art
import gruvi.track.Artist
import gruvi.track.Track

internal fun Track.row() =
    TrackRow(
        id = id.v,
        title = title,
        artists = artists.json(),
        albumId = album?.id?.v,
        albumTitle = album?.title,
        ms = ms,
        art = art?.url,
        kind = kind.name,
        explicit = explicit,
    )

internal fun TrackRow.track() =
    Track(
        id = Track.Id(id),
        title = title,
        artists = artists(artists),
        album = albumTitle?.let { Album(albumId?.let(Album::Id), it) },
        ms = ms,
        art = art?.let(::Art),
        kind = runCatching { Track.Kind.valueOf(kind) }.getOrDefault(Track.Kind.Other),
        explicit = explicit,
    )

internal fun ArtistRow.artist() = Artist(Artist.Id(id), name, art?.let(::Art))

internal fun AlbumRow.album() = Album(Album.Id(id), title, artists(artists), year, art?.let(::Art))

internal fun Event.row(ids: Ids) =
    EventRow(
        kind = kind.name,
        at = at,
        off = off,
        session = ctx.session,
        out = ctx.out.name,
        origin = ctx.from.name,
        track = track?.id?.v,
        ms = ms,
        query = query,
        artist = artist?.v,
        uid = ids.next(),
        dev = ids.dev,
    )
