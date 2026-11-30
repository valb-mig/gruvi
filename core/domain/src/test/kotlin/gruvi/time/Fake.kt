package gruvi.time

class Fake(var t: Long = 1_000) : Clock {
    override fun now() = t

    override fun off(at: Long) = -180
}
