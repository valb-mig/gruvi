package gruvi.infra.media

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import gruvi.source.Broke
import gruvi.source.Fault
import gruvi.util.soft
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import java.io.File
import java.io.IOException

class Gone(val fault: Fault) : IOException(fault.toString())

@UnstableApi
object Feed {
    private const val CACHE = 2L * 1024 * 1024 * 1024

    fun cache(ctx: Context): SimpleCache =
        SimpleCache(File(ctx.cacheDir, "audio"), LeastRecentlyUsedCacheEvictor(CACHE), StandaloneDatabaseProvider(ctx))

    fun source(ok: OkHttpClient, line: Line, cache: SimpleCache): DataSource.Factory {
        val http = OkHttpDataSource.Factory(ok)
        val resolving =
            ResolvingDataSource.Factory(http) { spec ->
                val id = Items.id(spec.uri) ?: return@Factory spec
                val l =
                    try {
                        runBlocking { line.open(id) }
                    } catch (e: Broke) {
                        throw Gone(e.fault)
                    }
                spec
                    .buildUpon()
                    .setUri(l.stream.url)
                    .setHttpRequestHeaders(spec.httpRequestHeaders + l.stream.headers)
                    .build()
            }
        return CacheDataSource
            .Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(resolving)
            .setCacheKeyFactory { spec: DataSpec -> Items.id(spec.uri)?.let { key(line, it) } ?: spec.key ?: spec.uri.toString() }
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    private fun key(line: Line, id: String): String =
        line.known(id) ?: soft { runBlocking { line.open(id) } }?.key ?: line.last(id)

    val policy: LoadErrorHandlingPolicy =
        object : DefaultLoadErrorHandlingPolicy() {
            override fun getRetryDelayMsFor(info: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
                val e = info.exception
                if (e is Gone) return C.TIME_UNSET
                if (e is HttpDataSource.InvalidResponseCodeException && e.responseCode in fatal) return C.TIME_UNSET
                if (info.errorCount > 3) return C.TIME_UNSET
                return minOf(info.errorCount * 1_000L, 4_000L)
            }
        }

    private val fatal = setOf(401, 403, 404, 410, 429)
}
