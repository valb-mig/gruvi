package gruvi.jvm.kv

interface Kv {
    fun get(k: String): String?

    fun set(k: String, v: String?)

    class Mem : Kv {
        private val map = mutableMapOf<String, String>()

        override fun get(k: String) = map[k]

        override fun set(k: String, v: String?) {
            if (v == null) map.remove(k) else map[k] = v
        }
    }
}
