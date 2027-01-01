package gruvi.tv.ui

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.media3.common.util.UnstableApi
import gruvi.tv.Graph

sealed interface Key {
    data object Home : Key

    data object Search : Key

    data object Library : Key

    data object Player : Key

    data object Likes : Key

    data class Mix(val id: String) : Key

    data class Playlist(val id: Long, val name: String) : Key

    data class Artist(val id: String, val name: String) : Key

    data class Album(val id: String, val title: String) : Key
}

class Nav {
    private val stack = mutableStateListOf<Key>(Key.Home)

    val top: Key get() = stack.last()
    val root: Key get() = stack.last { it == Key.Home || it == Key.Search || it == Key.Library }
    val deep: Boolean get() = stack.size > 1

    fun go(k: Key) {
        if (top != k) stack += k
    }

    fun tab(k: Key) {
        if (top == k) return
        stack.clear()
        stack += Key.Home
        if (k != Key.Home) stack += k
    }

    fun back() {
        if (deep) stack.removeAt(stack.lastIndex)
    }
}

@get:UnstableApi
val LocalGraph = staticCompositionLocalOf<Graph> { error("graph") }

val LocalNav = staticCompositionLocalOf<Nav> { error("nav") }
