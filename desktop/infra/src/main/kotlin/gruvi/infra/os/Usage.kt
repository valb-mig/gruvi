package gruvi.infra.os

import java.io.File

data class Usage(
    val audio: Long,
    val art: Long,
    val saved: Long,
    val cap: Long,
) {
    companion object {
        fun size(dir: File): Long =
            dir
                .walk()
                .filter { it.isFile }
                .sumOf { it.length() }
    }
}
