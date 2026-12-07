package gruvi.jvm.kv

import gruvi.jvm.codec.guest
import gruvi.jvm.codec.read
import gruvi.jvm.codec.tree
import gruvi.share.Guest
import gruvi.share.Guests
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

class Book(
    private val kv: Kv,
) : Guests {
    private val list = MutableStateFlow(load())

    override fun all(): StateFlow<List<Guest>> = list.asStateFlow()

    override suspend fun put(g: Guest) = save(list.value.filter { it.name != g.name } + g)

    override suspend fun drop(name: String) = save(list.value.filter { it.name != name })

    private fun save(v: List<Guest>) {
        list.value = v
        kv.set(KEY, if (v.isEmpty()) null else JsonArray(v.map { it.tree() }).toString())
    }

    private fun load(): List<Guest> = kv.get(KEY)?.let { s ->
        read(s, emptyList()) { e -> e.jsonArray.map { it.jsonObject.guest() } }
    }.orEmpty()

    private companion object {
        const val KEY = "guests"
    }
}
