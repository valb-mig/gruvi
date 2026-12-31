package gruvi.tv.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import gruvi.mix.Mix
import gruvi.play.State
import gruvi.source.Fault
import gruvi.taste.Moment
import gruvi.tv.R
import gruvi.tv.ui.kit.Kit

@Composable
fun names(list: List<String>): String {
    if (list.size < 2) return list.firstOrNull().orEmpty()
    return list.dropLast(1).joinToString(", ") + " " + stringResource(R.string.and) + " " + list.last()
}

@Composable
fun title(m: Mix): String =
    when (m.kind) {
        Mix.Kind.Now -> stringResource(R.string.now_title)
        Mix.Kind.Shows -> stringResource(R.string.shows_title)
        Mix.Kind.Daily ->
            m.name?.replaceFirstChar { it.uppercase() }
                ?: stringResource(R.string.daily, (m.id.removePrefix("daily").toIntOrNull() ?: 0) + 1)
        Mix.Kind.Weekly -> stringResource(R.string.weekly_title)
        Mix.Kind.Fresh -> stringResource(R.string.fresh_title)
        Mix.Kind.Based -> stringResource(R.string.based_title, m.name.orEmpty())
        Mix.Kind.Repeat -> stringResource(R.string.repeat_title)
        Mix.Kind.Again -> stringResource(R.string.again_title)
        Mix.Kind.Duo -> stringResource(R.string.duo_title, m.name.orEmpty())
        Mix.Kind.Style -> m.name?.replaceFirstChar { it.uppercase() } ?: names(m.seeds.map { it.name })
        Mix.Kind.Part -> part(m.name)
        Mix.Kind.Day -> stringResource(R.string.day)
    }

@Composable
private fun part(key: String?): String {
    val m = Moment.parse(key) ?: return stringResource(R.string.day)
    return stringResource(
        when (m.part) {
            Moment.Part.Dawn -> R.string.part_dawn
            Moment.Part.Morning -> R.string.part_morning
            Moment.Part.Afternoon -> R.string.part_afternoon
            Moment.Part.Night -> R.string.part_night
        },
    )
}

@Composable
private fun label(f: Fault): String {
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
fun label(s: State): String? =
    when (s) {
        State.Idle, State.Playing, State.Paused -> null
        is State.Resolving -> stringResource(R.string.state_resolving)
        is State.Loading -> stringResource(R.string.state_loading)
        is State.Stalled -> stringResource(R.string.state_stalled)
        is State.Recovering -> stringResource(R.string.state_recovering, label(s.fault), s.n, s.max)
        is State.Dead -> stringResource(R.string.state_dead, label(s.fault))
    }

@Composable
fun tone(s: State): Color =
    when (s) {
        is State.Recovering, is State.Stalled -> Kit.c.warn
        is State.Dead -> Kit.c.bad
        else -> Kit.c.sub
    }
