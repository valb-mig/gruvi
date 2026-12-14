package gruvi.infra.media

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import gruvi.event.Ctx
import gruvi.event.Route
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

class Net(ctx: Context) : Route {
    private val cm = ctx.getSystemService(ConnectivityManager::class.java)
    private val am = ctx.getSystemService(AudioManager::class.java)

    fun metered(): Boolean = cm.isActiveNetworkMetered

    fun online(): Boolean =
        cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true

    suspend fun await(ms: Long): Boolean =
        online() ||
            withTimeoutOrNull(ms) {
                suspendCancellableCoroutine { c ->
                    val cb =
                        object : ConnectivityManager.NetworkCallback() {
                            override fun onAvailable(n: Network) {
                                runCatching { cm.unregisterNetworkCallback(this) }
                                if (c.isActive) c.resume(true)
                            }
                        }
                    cm.registerDefaultNetworkCallback(cb)
                    c.invokeOnCancellation { runCatching { cm.unregisterNetworkCallback(cb) } }
                }
            } ?: false

    override fun out(): Ctx.Out {
        val kinds = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { it.type }.toSet()
        return when {
            kinds.any { it in blue } -> Ctx.Out.Bluetooth
            kinds.any { it in wired } -> Ctx.Out.Wired
            else -> Ctx.Out.Speaker
        }
    }

    fun outs(): Flow<Ctx.Out> =
        callbackFlow {
            val cb =
                object : AudioDeviceCallback() {
                    override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) {
                        trySend(out())
                    }

                    override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) {
                        trySend(out())
                    }
                }
            trySend(out())
            am.registerAudioDeviceCallback(cb, Handler(Looper.getMainLooper()))
            awaitClose { am.unregisterAudioDeviceCallback(cb) }
        }.distinctUntilChanged()

    private companion object {
        val blue =
            setOf(
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                AudioDeviceInfo.TYPE_BLE_SPEAKER,
            )
        val wired =
            setOf(
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_USB_HEADSET,
            )
    }
}
