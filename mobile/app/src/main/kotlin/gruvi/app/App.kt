package gruvi.app

import android.app.Application
import androidx.media3.common.util.UnstableApi
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import gruvi.infra.Host
import okio.Path.Companion.toOkioPath

@UnstableApi
class App :
    Application(),
    Host,
    SingletonImageLoader.Factory {
    val graph by lazy { Graph(this) }

    override val parts get() = graph.parts
    override val chef get() = graph.chef
    override val mixes get() = graph.mixes
    override val backup get() = graph.backup

    override fun wall() {
        graph.wall.tryEmit(Unit)
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader
            .Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { graph.ok })) }
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.15).build() }
            .diskCache {
                DiskCache
                    .Builder()
                    .directory(graph.img.toOkioPath())
                    .maxSizeBytes(100L * 1024 * 1024)
                    .build()
            }.build()
}
