package gruvi.infra.db

import java.util.UUID

class Ids(val dev: String) {
    fun next(): String = fresh()

    companion object {
        fun fresh(): String = UUID.randomUUID().toString().replace("-", "")
    }
}
