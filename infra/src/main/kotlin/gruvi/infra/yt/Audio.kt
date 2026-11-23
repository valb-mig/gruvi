package gruvi.infra.yt

import com.metrolist.innertubex.extraction.AudioQuality
import com.metrolist.innertubex.extraction.ContentHints
import com.metrolist.innertubex.extraction.ExtractedStream
import com.metrolist.innertubex.extraction.InnerTubeExtractor
import com.metrolist.innertubex.extraction.StreamResolveException
import com.metrolist.innertubex.extraction.StreamResolveException.Reason
import com.metrolist.innertubex.extraction.potoken.PoTokenException
import gruvi.source.Broke
import gruvi.source.Fault
import gruvi.source.Fault.Kind
import gruvi.source.Fmt
import gruvi.source.Stream
import gruvi.source.Streams
import gruvi.source.Tier
import gruvi.track.Track
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class Audio(
    private val plain: InnerTubeExtractor,
    private val strong: InnerTubeExtractor?,
) : Streams {
    private val hints = ContentHints().withStreamCapabilities(allowHls = false, allowSabr = false)

    override suspend fun open(
        id: Track.Id,
        tier: Tier,
        avoid: Set<String>,
        hard: Boolean,
    ): Stream {
        val ex = if (hard) strong ?: plain else plain
        val q =
            when (tier) {
                Tier.Eco -> AudioQuality.LOW
                Tier.Auto -> AudioQuality.AUTO
                Tier.Max -> AudioQuality.HIGH
            }
        val s =
            try {
                ex.extract(id.v, hints, avoid, q)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw Broke(fault(e), e)
            } ?: throw Broke(Fault(Kind.Unplayable))
        return map(s)
    }

    private fun map(s: ExtractedStream) =
        Stream(
            url = s.audioUrl,
            fmt = Fmt(s.itag, codec(s), (s.bitrate ?: 0) / 1000, s.clientName),
            until = s.expiresAt?.toEpochMilliseconds(),
            len = s.contentLengthBytes,
            headers = s.headers,
            chunk = s.rangeChunkSizeBytes.takeIf { (s.requireBoundedRange || s.useRangeChunks) && it > 0 },
            hls = s.mimeType?.contains("mpegurl", true) == true,
        )

    private fun codec(s: ExtractedStream): Fmt.Codec {
        val c = "${s.codecs} ${s.mimeType}".lowercase()
        return when {
            "opus" in c -> Fmt.Codec.Opus
            "mp4a" in c || "aac" in c -> Fmt.Codec.Aac
            else -> Fmt.Codec.Other
        }
    }

    private fun fault(e: Exception): Fault =
        when (e) {
            is StreamResolveException ->
                when (e.reason) {
                    Reason.NETWORK -> Fault(Kind.Network)
                    Reason.NO_PLAYABLE_STREAM -> Fault(Kind.Token)
                    Reason.UNKNOWN -> Fault(Kind.Unknown)
                    else -> Fault(Kind.Unplayable)
                }
            is PoTokenException -> Fault(Kind.Token)
            is IOException -> Fault(Kind.Network)
            else -> Fault(Kind.Unknown)
        }
}
