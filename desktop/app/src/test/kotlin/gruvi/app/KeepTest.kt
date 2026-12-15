package gruvi.app

import org.junit.Assert.assertEquals
import org.junit.Test

class KeepTest {
    @Test
    fun short() = assertEquals(0, window(300, 120, 500))

    @Test
    fun early() = assertEquals(10, window(600, 10, 500))

    @Test
    fun late() = assertEquals(100, window(600, 550, 500))

    @Test
    fun last() = assertEquals(100, window(600, 599, 500))

    @Test
    fun none() = assertEquals(0, window(600, -1, 500))
}
