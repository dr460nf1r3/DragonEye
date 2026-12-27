package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.AlertFilter
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.feature.alerts.component.NAME_LABEL

/** The grouping and the filters of the user. An empty filter shows all alerts. */
@Immutable
@Serializable
internal data class ListChoice(
    val groupBy: List<String> = listOf(NAME_LABEL),
    val filter: AlertFilter = AlertFilter(),
)

internal fun ListChoice.hasState(state: StateChoice): Boolean = filter.states.containsAll(state.states)

internal fun ListChoice.withLabel(name: String): ListChoice = copy(groupBy = groupBy.toSet().toggled(name).toList())

internal fun ListChoice.withSeverity(severity: AlertSeverity): ListChoice =
    copy(filter = filter.copy(severities = filter.severities.toggled(severity)))

internal fun ListChoice.withState(state: StateChoice): ListChoice {
    val states = if (hasState(state)) filter.states - state.states else filter.states + state.states
    return copy(filter = filter.copy(states = states))
}

internal fun ListChoice.withReceiver(receiver: String): ListChoice =
    copy(filter = filter.copy(receivers = filter.receivers.toggled(receiver)))

internal fun ListChoice.withMatcher(matcher: LabelMatcher): ListChoice =
    copy(filter = filter.copy(matchers = (filter.matchers + matcher).distinct()))

internal fun ListChoice.withoutMatcher(matcher: LabelMatcher): ListChoice =
    copy(filter = filter.copy(matchers = filter.matchers - matcher))

internal fun ListChoice.withoutFilters(): ListChoice = ListChoice(groupBy = groupBy)

private fun <T> Set<T>.toggled(value: T): Set<T> = if (value in this) this - value else this + value
