package gruvi.infra.win

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.ConcurrentHashMap

enum class Part(
    val code: Int,
) {
    Body(1),
    Grip(2),
    Min(8),
    Max(9),
    Close(20),
    ;

    val button get() = this == Min || this == Max || this == Close

    companion object {
        fun of(code: Int) = entries.firstOrNull { it.code == code } ?: Body
    }
}

data class Area(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    fun holds(
        x: Float,
        y: Float,
    ) = x >= left && x < right && y >= top && y < bottom
}

class Zone {
    @Volatile
    var height = 0f

    @Volatile
    var button = 0f

    @Volatile
    var strip = 0f

    private val solid = ConcurrentHashMap<String, Area>()
    private val hovered = MutableStateFlow(Part.Body)
    private val full = MutableStateFlow(false)
    val hot: StateFlow<Part> = hovered
    val zoomed: StateFlow<Boolean> = full

    fun solid(
        name: String,
        area: Area,
    ) {
        solid[name] = area
    }

    fun at(
        x: Float,
        y: Float,
        width: Float,
    ): Part =
        when {
            y < 0 || y >= height || x < 0 || x >= width -> Part.Body
            x >= width - button -> Part.Close
            x >= width - button * 2 -> Part.Max
            x >= width - button * 3 -> Part.Min
            strip > 0f -> if (y < strip) Part.Grip else Part.Body
            solid.values.any { it.holds(x, y) } -> Part.Body
            else -> Part.Grip
        }

    internal fun hover(p: Part) {
        hovered.value = p
    }

    internal fun zoom(on: Boolean) {
        full.value = on
    }
}
