package gruvi.db

import gruvi.event.Event
import gruvi.event.Log

class Journal(
    private val dao: Dao,
    private val ids: Ids,
) : Log {
    override suspend fun put(e: Event) {
        e.track?.let { t ->
            val row = t.row()
            dao.put(if (row.ms == null) row.copy(ms = dao.track(row.id)?.ms) else row)
        }
        dao.put(e.row(ids))
    }
}
