package gruvi.lib

import gruvi.track.Art

interface Covers {
    fun of(id: Playlist.Id): Art?

    suspend fun set(id: Playlist.Id, image: ByteArray?)

    data object None : Covers {
        override fun of(id: Playlist.Id): Art? = null

        override suspend fun set(id: Playlist.Id, image: ByteArray?) = Unit
    }
}
