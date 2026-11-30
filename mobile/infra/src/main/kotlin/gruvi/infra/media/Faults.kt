package gruvi.infra.media

import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import gruvi.source.Fault
import gruvi.source.Fault.Kind
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@UnstableApi
object Faults {
    fun of(e: PlaybackException, client: String?): Fault {
        var c: Throwable? = e
        while (c != null) {
            when (c) {
                is Gone -> return c.fault
                is HttpDataSource.InvalidResponseCodeException ->
                    return when (c.responseCode) {
                        401, 403, 429 -> Fault(Kind.Forbidden, c.responseCode, client)
                        404, 410 -> Fault(Kind.Expired, c.responseCode, client)
                        else -> Fault(Kind.Unknown, c.responseCode, client)
                    }
                is UnknownHostException, is ConnectException, is SocketTimeoutException -> return Fault(Kind.Network, client = client)
            }
            c = c.cause
        }
        return when (e.errorCode) {
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            -> Fault(Kind.Network, client = client)
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> Fault(Kind.Forbidden, client = client)
            in 3000..4999 -> Fault(Kind.Decode, client = client)
            else -> Fault(Kind.Unknown, client = client)
        }
    }
}
