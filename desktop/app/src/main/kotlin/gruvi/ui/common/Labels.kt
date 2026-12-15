package gruvi.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import gruvi.play.State
import gruvi.play.Step
import gruvi.source.Fault
import gruvi.source.Fmt
import gruvi.track.Track
import gruvi.ui.kit.Kit
import gruvi.ui.res.R
import gruvi.ui.res.fault_decode
import gruvi.ui.res.fault_expired
import gruvi.ui.res.fault_forbidden
import gruvi.ui.res.fault_network
import gruvi.ui.res.fault_stall
import gruvi.ui.res.fault_token
import gruvi.ui.res.fault_unknown
import gruvi.ui.res.fault_unplayable
import gruvi.ui.res.kind_clip
import gruvi.ui.res.kind_live
import gruvi.ui.res.kind_other
import gruvi.ui.res.kind_topic
import gruvi.ui.res.kind_upload
import gruvi.ui.res.state_dead
import gruvi.ui.res.state_idle
import gruvi.ui.res.state_loading
import gruvi.ui.res.state_paused
import gruvi.ui.res.state_playing
import gruvi.ui.res.state_resolving
import gruvi.ui.res.state_stalled
import gruvi.ui.res.step_alt
import gruvi.ui.res.step_give
import gruvi.ui.res.step_mint
import gruvi.ui.res.step_refresh
import gruvi.ui.res.step_switch
import gruvi.ui.res.step_wait
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import java.util.Locale

val br: Locale = Locale.forLanguageTag("pt-BR")

fun decibels(db: Double): String = String.format(br, "%.1f dB", db).replace('-', '\u2212')

@Composable
fun label(k: Track.Kind): String =
    stringResource(
        when (k) {
            Track.Kind.Topic -> R.string.kind_topic
            Track.Kind.Clip -> R.string.kind_clip
            Track.Kind.Upload -> R.string.kind_upload
            Track.Kind.Live -> R.string.kind_live
            Track.Kind.Other -> R.string.kind_other
        },
    )

fun label(c: Fmt.Codec): String =
    when (c) {
        Fmt.Codec.Opus -> "Opus"
        Fmt.Codec.Aac -> "AAC"
        Fmt.Codec.Other -> "?"
    }

@Composable
fun label(f: Fault): String {
    val base =
        stringResource(
            when (f.kind) {
                Fault.Kind.Forbidden -> R.string.fault_forbidden
                Fault.Kind.Expired -> R.string.fault_expired
                Fault.Kind.Token -> R.string.fault_token
                Fault.Kind.Unplayable -> R.string.fault_unplayable
                Fault.Kind.Network -> R.string.fault_network
                Fault.Kind.Decode -> R.string.fault_decode
                Fault.Kind.Stall -> R.string.fault_stall
                Fault.Kind.Unknown -> R.string.fault_unknown
            },
        )
    return f.code?.let { "$base ($it)" } ?: base
}

@Composable
fun label(s: Step): String =
    stringResource(
        when (s) {
            Step.Refresh -> R.string.step_refresh
            Step.Switch -> R.string.step_switch
            Step.Mint -> R.string.step_mint
            Step.Wait -> R.string.step_wait
            Step.Alt -> R.string.step_alt
            Step.Give -> R.string.step_give
        },
    )

@Composable
fun label(s: State): String =
    when (s) {
        State.Idle -> stringResource(R.string.state_idle)
        is State.Resolving -> stringResource(R.string.state_resolving)
        is State.Loading -> stringResource(R.string.state_loading)
        State.Playing -> stringResource(R.string.state_playing)
        State.Paused -> stringResource(R.string.state_paused)
        is State.Stalled -> stringResource(R.string.state_stalled)
        is State.Recovering -> "${label(s.fault)} · ${label(s.step)} · ${s.n}/${s.max}"
        is State.Dead -> stringResource(R.string.state_dead, label(s.fault))
    }

@Composable
fun tone(s: State): Color =
    when (s) {
        is State.Recovering, is State.Stalled -> Kit.c.warn
        is State.Dead -> Kit.c.bad
        is State.Resolving, is State.Loading -> Kit.c.info
        else -> Kit.c.ok
    }

fun calm(s: State) = s is State.Playing || s is State.Paused || s is State.Idle

@Composable
fun count(
    id: PluralStringResource,
    n: Int,
): String = pluralStringResource(id, n, n)

fun bytes(n: Long): String {
    val mb = n / (1024.0 * 1024.0)
    return if (mb >= 1024) String.format(br, "%.1f GB", mb / 1024) else String.format(br, "%.0f MB", mb)
}
