package gruvi.update

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChannelTest {
    private fun rel(tag: String) = Release(tag, 0, "https://github.com/valb-mig/gruvi/releases/tag/$tag", emptyList())

    private val all = listOf(rel("v0.9.0"), rel("desktop-v0.3.0"), rel("v0.10.0"), rel("desktop-v0.2.0"), rel("nightly"), rel("v1.0"))

    @Test
    fun versionsCompareByNumberNotText() {
        assertTrue(Version(0, 10, 0) > Version(0, 9, 0))
        assertTrue(Version(1, 0, 0) > Version(0, 99, 99))
        assertEquals("0.10.0", Version.of("0.10.0").toString())
        assertNull(Version.of("1.0"))
        assertNull(Version.of("0.9.x"))
    }

    @Test
    fun phoneTakesNewestPlainTag() {
        assertEquals("v0.10.0", Channel.Phone.newer(all, Version(0, 9, 0))?.tag)
    }

    @Test
    fun pcTakesNewestDesktopTag() {
        assertEquals("desktop-v0.3.0", Channel.Pc.newer(all, Version(0, 2, 0))?.tag)
    }

    @Test
    fun sameOrOlderIsNotNewer() {
        assertNull(Channel.Phone.newer(all, Version(0, 10, 0)))
        assertNull(Channel.Pc.newer(all, Version(0, 3, 0)))
        assertNull(Channel.Pc.newer(all, Version(0, 4, 0)))
    }

    @Test
    fun channelsIgnoreEachOther() {
        assertNull(Channel.Phone.version(rel("desktop-v0.3.0")))
        assertNull(Channel.Pc.version(rel("v0.9.0")))
    }
}
