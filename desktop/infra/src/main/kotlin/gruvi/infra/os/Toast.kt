package gruvi.infra.os

import java.io.File

fun interface Toast {
    fun show(
        title: String,
        body: String,
        art: File?,
    )
}
