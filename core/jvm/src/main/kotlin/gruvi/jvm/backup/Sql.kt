package gruvi.jvm.backup

interface Sql : AutoCloseable {
    fun exec(q: String)

    fun long(q: String): Long?
}
