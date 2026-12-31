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
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import gruvi.jvm.media.Line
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
    const val CACHE = 2L * 1024 * 1024 * 1024

    fun cache(ctx: Context, max: Long = CACHE): SimpleCache =
        SimpleCache(File(ctx.cacheDir, "audio"), LeastRecentlyUsedCacheEvictor(max), StandaloneDatabaseProvider(ctx))

    fun vault(ctx: Context): SimpleCache = SimpleCache(File(ctx.filesDir, "vault"), NoOpCacheEvictor(), StandaloneDatabaseProvider(ctx))

    fun lru(ok: OkHttpClient, line: Line, cache: SimpleCache, vault: SimpleCache, save: Boolean = false): CacheDataSource.Factory {
        val resolving =
            ResolvingDataSource.Factory(Chain.Factory(OkHttpDataSource.Factory(ok))) { spec ->
                val id = Items.id(spec.uri) ?: return@Factory spec
                val l =
                    try {
                        runBlocking { line.open(id, save) }
                    } catch (e: Broke) {
                        throw Gone(e.fault)
                    }
                spec
                    .buildUpon()
                    .setUri(l.stream.url)
                    .setHttpRequestHeaders(spec.httpRequestHeaders + l.stream.headers)
                    .build()
            }
        return layer(cache, resolving, line, vault, save)
    }

    fun source(ok: OkHttpClient, line: Line, cache: SimpleCache, vault: SimpleCache): DataSource.Factory =
        layer(vault, lru(ok, line, cache, vault), line, vault).setCacheWriteDataSinkFactory(null)

    fun saver(ok: OkHttpClient, line: Line, cache: SimpleCache, vault: SimpleCache): CacheDataSource.Factory =
        layer(vault, lru(ok, line, cache, vault, true), line, vault, true)

    private fun layer(
        cache: SimpleCache,
        up: DataSource.Factory,
        line: Line,
        vault: SimpleCache,
        save: Boolean = false,
    ): CacheDataSource.Factory =
        CacheDataSource
            .Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(up)
            .setCacheKeyFactory { spec: DataSpec ->
                Items.id(spec.uri)?.let { key(line, vault, it, save) } ?: spec.key
                    ?: spec.uri.toString()
            }
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

    private fun key(line: Line, vault: SimpleCache, id: String, save: Boolean): String =
        line.known(id)
            ?: line.last(id).takeIf { vault.getCachedSpans(it).isNotEmpty() }
            ?: soft { runBlocking { line.open(id, save) } }?.key
            ?: line.last(id)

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
