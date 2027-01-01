package gruvi.tv.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import gruvi.util.soft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface Load<out T> {
    data object Wait : Load<Nothing>

    data object Fail : Load<Nothing>

    data class Done<T>(val v: T) : Load<T>
}

@Composable
fun <T : Any> load(
    id: String,
    turn: Int = 0,
    get: suspend () -> T,
): Load<T> {
    val s by produceState<Load<T>>(Load.Wait, id, turn) {
        value = Load.Wait
        value = withContext(Dispatchers.IO) { soft { get() } }?.let { Load.Done(it) } ?: Load.Fail
    }
    return s
}
