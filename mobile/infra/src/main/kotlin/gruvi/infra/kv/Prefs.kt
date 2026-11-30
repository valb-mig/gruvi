package gruvi.infra.kv

import android.content.Context
import gruvi.jvm.kv.Kv

class Prefs(ctx: Context, name: String = "gruvi") : Kv {
    private val p = ctx.getSharedPreferences(name, Context.MODE_PRIVATE)

    override fun get(k: String): String? = p.getString(k, null)

    override fun set(k: String, v: String?) {
        val e = p.edit()
        if (v == null) e.remove(k) else e.putString(k, v)
        e.apply()
    }
}
