package gruvi.infra.kv

import android.content.Context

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

    class Prefs(ctx: Context, name: String = "gruvi") : Kv {
        private val p = ctx.getSharedPreferences(name, Context.MODE_PRIVATE)

        override fun get(k: String): String? = p.getString(k, null)

        override fun set(k: String, v: String?) {
            val e = p.edit()
            if (v == null) e.remove(k) else e.putString(k, v)
            e.apply()
        }
    }
}
