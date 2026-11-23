package gruvi.util

import kotlin.coroutines.cancellation.CancellationException

inline fun <T> soft(block: () -> T): T? =
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
