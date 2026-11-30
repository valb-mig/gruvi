package gruvi.infra.db

import gruvi.event.Event
import gruvi.event.Log

class Journal(
    private val dao: Dao,
    private val ids: Ids,
) : Log {
    override suspend fun put(e: Event) {
        e.track?.let { dao.put(it.row()) }
        dao.put(e.row(ids))
    }
}
