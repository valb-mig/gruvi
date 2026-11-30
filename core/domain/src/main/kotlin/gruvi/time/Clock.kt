package gruvi.time

import java.util.TimeZone

interface Clock {
    fun now(): Long

    fun off(at: Long): Int

    object Sys : Clock {
        override fun now() = System.currentTimeMillis()

        override fun off(at: Long) = TimeZone.getDefault().getOffset(at) / 60_000
    }
}
