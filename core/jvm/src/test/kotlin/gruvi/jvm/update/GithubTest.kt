package gruvi.jvm.update

import gruvi.jvm.net.Http
import gruvi.update.Channel
import gruvi.update.Version
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Before
import org.junit.Test

class GithubTest {
    private val github = Github(Http.ktor(Http.ok()))

    @Before
    fun live() = Assume.assumeTrue(System.getProperty("live") == "1")

    @Test
    fun readsReleasesWithAssets() =
        runBlocking {
            val all = github.all()
            val phone = Channel.Phone.newer(all, Version(0, 0, 0))!!
            val pc = Channel.Pc.newer(all, Version(0, 0, 0))!!
            assertNotNull(phone.asset("gruvi.apk"))
            assertTrue(phone.asset("gruvi.apk")!!.size > 1_000_000)
            assertTrue(pc.asset("gruvi-setup.exe")!!.size > 1_000_000)
            assertTrue(phone.asset("gruvi.apk")!!.digest!!.startsWith("sha256:"))
            assertTrue(pc.asset("gruvi-desktop.tar.gz")!!.url.startsWith("https://github.com/"))
            assertEquals(null, Channel.Phone.newer(all, Version(99, 0, 0)))
            println("celular ${phone.tag} · pc ${pc.tag}")
        }
}
