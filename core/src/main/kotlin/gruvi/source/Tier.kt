package gruvi.source

enum class Tier {
    Eco,
    Auto,
    Max,
    ;

    fun on(metered: Boolean): Tier =
        when {
            this != Auto -> this
            metered -> Eco
            else -> Max
        }
}
