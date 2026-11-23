package gruvi.event

object Judge {
    const val SKIP = 30_000L
    const val FULL = 0.8

    fun of(played: Long, len: Long?, ended: Boolean): Event.Kind =
        when {
            ended -> Event.Kind.Full
            len != null && len > 0 && played >= len * FULL -> Event.Kind.Full
            played < SKIP -> Event.Kind.Skip
            else -> Event.Kind.Part
        }
}
