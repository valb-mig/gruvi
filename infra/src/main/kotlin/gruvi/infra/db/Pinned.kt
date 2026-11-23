package gruvi.infra.db

import gruvi.source.Pin
import gruvi.source.Pins
import gruvi.track.Track

class Pinned(private val dao: Dao) : Pins {
    override suspend fun get(id: Track.Id): Pin? {
        val p = dao.pin(id.v) ?: return null
        val src = dao.track(p.src)?.track() ?: return null
        return Pin(src, runCatching { Pin.By.valueOf(p.by) }.getOrDefault(Pin.By.Auto))
    }

    override suspend fun set(id: Track.Id, pin: Pin?) {
        if (pin == null) return dao.unpin(id.v)
        dao.put(pin.src.row())
        dao.put(PinRow(id.v, pin.src.id.v, pin.by.name))
    }
}
