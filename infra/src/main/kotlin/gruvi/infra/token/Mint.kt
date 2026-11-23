package gruvi.infra.token

import android.annotation.SuppressLint
import android.content.Context
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.metrolist.innertubex.extraction.potoken.PoTokenException
import com.metrolist.innertubex.extraction.potoken.WebPageAttestationContext
import com.metrolist.innertubex.extraction.potoken.parseAttestationChallengeData
import com.metrolist.innertubex.extraction.potoken.parseAttestationInterpreterUrl
import com.metrolist.innertubex.extraction.potoken.parseIntegrityTokenData
import com.metrolist.innertubex.extraction.potoken.parseWebPageAttestationContext
import com.metrolist.innertubex.extraction.potoken.requireTrustedAttestationInterpreterUrl
import com.metrolist.innertubex.extraction.potoken.stringToU8
import com.metrolist.innertubex.extraction.potoken.u8ToBase64
import gruvi.util.soft
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.Duration.Companion.milliseconds

@SuppressLint("SetJavaScriptEnabled")
internal class Mint private constructor(
    private val web: WebView,
    private val visitor: String,
    private val video: String,
    private val boot: CancellableContinuation<Mint>,
) {
    private val scope = MainScope()
    private val done = AtomicBoolean(false)
    private val seq = AtomicLong()
    private val waits = ConcurrentHashMap<String, CancellableContinuation<String>>()
    private val fail = CoroutineExceptionHandler { _, e -> abort(e) }

    @Volatile
    private var closed = false

    @Volatile
    var until = Long.MAX_VALUE
        private set

    @Volatile
    var dead = false
        private set

    val stale get() = System.currentTimeMillis() >= until

    init {
        web.settings.apply {
            javaScriptEnabled = true
            userAgentString = UA
            blockNetworkLoads = true
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
        }
        web.addJavascriptInterface(this, BRIDGE)
        web.webChromeClient = WebChromeClient()
        web.webViewClient = Guard()
    }

    suspend fun make(id: String): String {
        if (closed || dead || stale) throw PoTokenException("BotGuard minter is unavailable")
        val key = "${seq.incrementAndGet()}"
        return try {
            withTimeout(MAKE.milliseconds) { withContext(Dispatchers.Main) { ask(key, id) } }
        } catch (_: TimeoutCancellationException) {
            dead = true
            waits.remove(key)
            throw PoTokenException("BotGuard token generation timed out")
        }
    }

    fun close() {
        if (closed) return
        closed = true
        scope.cancel()
        flush(PoTokenException("BotGuard minter closed"))
        if (Looper.myLooper() == Looper.getMainLooper()) wipe() else web.post { wipe() }
    }

    @JavascriptInterface
    fun start() = go { solve(parseWebPageAttestationContext(page())) }

    @JavascriptInterface
    fun solved(res: String) = go { arm(integrity(res)) }

    @JavascriptInterface
    fun ready() {
        if (done.compareAndSet(false, true) && boot.isActive) boot.resume(this)
    }

    @JavascriptInterface
    fun fault(e: String) = abort(PoTokenException(e))

    @JavascriptInterface
    fun got(key: String, bytes: String) {
        val c = waits.remove(key) ?: return
        val t = soft { u8ToBase64(bytes) }
        if (t != null) c.resume(t) else c.resumeWithException(PoTokenException("BotGuard returned an invalid token"))
    }

    @JavascriptInterface
    fun lost(key: String, e: String) {
        waits.remove(key)?.resumeWithException(PoTokenException(e))
    }

    private fun boot() =
        go {
            val a = web.context.assets
            val html = withContext(Dispatchers.IO) { a.open(PAGE).bufferedReader().use { it.readText() } }
            web.loadDataWithBaseURL(BASE, html.replaceFirst("</script>", "\n$BRIDGE.start()</script>"), "text/html", "utf-8", null)
        }

    private suspend fun solve(a: WebPageAttestationContext) {
        val js = script(parseAttestationInterpreterUrl(a.challenge))
        val data = parseAttestationChallengeData(a.challenge, js)
        eval(
            """
            try {
                globalThis.yt = { config_: { EVENT_ID: ${JsonPrimitive(a.eventId)} } };
                window.yt = globalThis.yt;
                const data = $data;
                runBotGuard(data).then(function(result) {
                    globalThis.webPoSignalOutput = result.webPoSignalOutput;
                    $BRIDGE.solved(result.botguardResponse);
                }).catch(function(error) {
                    $BRIDGE.fault(String(error));
                });
            } catch (error) {
                $BRIDGE.fault(String(error));
            }
            """.trimIndent(),
        )
    }

    private fun arm(raw: String) {
        val t = parseIntegrityTokenData(raw)
        until = System.currentTimeMillis() + (t.lifetimeSeconds - MARGIN).coerceAtLeast(60L) * 1000L
        eval(
            """
            try {
                globalThis.integrityToken = ${t.tokenJavaScript};
                createPoTokenMinter(webPoSignalOutput, integrityToken).then(function() {
                    $BRIDGE.ready();
                }).catch(function(error) {
                    $BRIDGE.fault(String(error));
                });
            } catch (error) {
                $BRIDGE.fault(String(error));
            }
            """.trimIndent(),
        )
    }

    private suspend fun ask(key: String, id: String): String =
        suspendCancellableCoroutine { c ->
            waits[key] = c
            c.invokeOnCancellation { waits.remove(key) }
            eval(
                """
                (function() {
                    const key = "$key";
                    try {
                        obtainPoToken(${stringToU8(id)}).then(function(token) {
                            $BRIDGE.got(key, token.join(","));
                        }).catch(function(error) {
                            $BRIDGE.lost(key, String(error));
                        });
                    } catch (error) {
                        $BRIDGE.lost(key, String(error));
                    }
                })();
                """.trimIndent(),
            )
        }

    private suspend fun page(): String =
        fetch(
            Request
                .Builder()
                .url(WATCH.toHttpUrl().newBuilder().addQueryParameter("v", video).build())
                .header("User-Agent", UA)
                .header("Accept", "text/html")
                .header("X-Goog-Visitor-Id", visitor)
                .header("Cookie", CONSENT)
                .get()
                .build(),
            PAGE_MAX,
        )

    private suspend fun script(url: String): String {
        val u =
            requireTrustedAttestationInterpreterUrl(url).toHttpUrlOrNull()
                ?: throw PoTokenException("BotGuard returned an invalid interpreter URL")
        return fetch(Request.Builder().url(u).header("User-Agent", UA).get().build(), SCRIPT_MAX)
    }

    private suspend fun integrity(res: String): String =
        fetch(
            Request
                .Builder()
                .url(GENERATE)
                .header("User-Agent", UA)
                .header("Accept", "application/json")
                .header("x-goog-api-key", API_KEY)
                .header("x-user-agent", "grpc-web-javascript/0.1")
                .post("[\"$REQUEST_KEY\",${JsonPrimitive(res)}]".toRequestBody(PROTO.toMediaType()))
                .build(),
            BG_MAX,
        )

    private suspend fun fetch(req: Request, max: Long): String =
        withContext(Dispatchers.IO) {
            http.newCall(req).execute().use { r ->
                if (!r.isSuccessful) throw PoTokenException("BotGuard request failed with HTTP ${r.code}")
                r.body.cap(max).ifBlank { throw PoTokenException("BotGuard returned an empty response") }
            }
        }

    private fun eval(js: String) = web.evaluateJavascript(js, null)

    private fun go(block: suspend () -> Unit) {
        scope.launch(fail) { block() }
    }

    private fun abort(e: Throwable) {
        close()
        if (done.compareAndSet(false, true) && boot.isActive) boot.resumeWithException(e)
    }

    private fun flush(e: Throwable) {
        waits.values.forEach { if (it.isActive) it.resumeWithException(e) }
        waits.clear()
    }

    private fun wipe() {
        soft {
            web.loadUrl("about:blank")
            web.removeJavascriptInterface(BRIDGE)
            web.removeAllViews()
            web.destroy()
        }
    }

    private inner class Guard : WebViewClient() {
        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            dead = true
            abort(PoTokenException("BotGuard WebView renderer exited"))
            return true
        }
    }

    companion object {
        private const val PAGE = "token.html"
        private const val BRIDGE = "Bridge"
        private const val BASE = "https://www.youtube.com"
        private const val WATCH = "https://www.youtube.com/watch"
        private const val GENERATE = "https://www.youtube.com/api/jnn/v1/GenerateIT"
        private const val REQUEST_KEY = "O43z0dpjhgX20SCx4KAo"
        private const val API_KEY = "AIzaSyDyT5W0Jh49F30Pqqtyfdf7pDLFKLJoAnw"
        private const val CONSENT = "SOCS=CAI"
        private const val PROTO = "application/json+protobuf"
        private const val UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
                "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        private const val OPEN = 17_000L
        private const val MAKE = 5_000L
        private const val MARGIN = 600L
        private const val BG_MAX = 1L * 1024 * 1024
        private const val PAGE_MAX = 4L * 1024 * 1024
        private const val SCRIPT_MAX = 8L * 1024 * 1024
        private val http by lazy { OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).build() }

        suspend fun open(ctx: Context, visitor: String, video: String, warm: WebView?): Mint {
            var made: Mint? = null
            try {
                return withTimeout(OPEN.milliseconds) {
                    withContext(Dispatchers.Main) {
                        suspendCancellableCoroutine { c ->
                            made = Mint(warm ?: WebView(ctx.applicationContext), visitor, video, c).also { m ->
                                c.invokeOnCancellation { m.close() }
                                m.boot()
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(NonCancellable + Dispatchers.Main) { made?.close() ?: warm?.destroy() }
                throw e
            }
        }
    }
}

private fun ResponseBody.cap(max: Long): String {
    if (contentLength() > max) throw PoTokenException("Response exceeded $max bytes")
    return source().use { s ->
        if (s.request(max + 1)) throw PoTokenException("Response exceeded $max bytes")
        s.buffer.readUtf8()
    }
}
