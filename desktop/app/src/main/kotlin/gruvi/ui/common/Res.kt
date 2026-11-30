package gruvi.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import kotlin.coroutines.cancellation.CancellationException

sealed interface Res<out T> {
    data object Wait : Res<Nothing>

    data class Ok<T>(
        val v: T,
    ) : Res<T>

    data class Err(
        val e: Throwable,
    ) : Res<Nothing>
}

@Composable
fun <T> load(
    vararg keys: Any?,
    block: suspend () -> T,
): State<Res<T>> =
    produceState<Res<T>>(Res.Wait, *keys) {
        value =
            try {
                Res.Ok(block())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Res.Err(e)
            }
    }
