package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.accepts
import org.dr460nf1r3.dragoneye.core.alerts.groupedBy
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed

@Immutable
internal sealed interface AlertListState {
    data object Loading : AlertListState

    data object NoProfile : AlertListState

    data object NoAlertmanager : AlertListState

    data class Failed(
        val error: StackError,
    ) : AlertListState

    data class Content(
        val loaded: AlertFeed.State.Loaded,
        val choice: ListChoice,
        val groups: List<AlertGroup>,
        /** The active alerts of each severity, also the ones that the filter hides. */
        val summary: Map<AlertSeverity, Int>,
        /** The labels that at least one alert has. */
        val labelNames: List<String>,
        val receivers: List<String>,
    ) : AlertListState
}

internal fun AlertFeed.State.toListState(choice: ListChoice): AlertListState =
    when (this) {
        AlertFeed.State.Loading -> AlertListState.Loading
        AlertFeed.State.NoProfile -> AlertListState.NoProfile
        AlertFeed.State.NoAlertmanager -> AlertListState.NoAlertmanager
        is AlertFeed.State.Failed -> AlertListState.Failed(error)
        is AlertFeed.State.Loaded -> toContent(choice)
    }

private fun AlertFeed.State.Loaded.toContent(choice: ListChoice): AlertListState.Content =
    AlertListState.Content(
        loaded = this,
        choice = choice,
        groups = alerts.filter(choice.filter::accepts).groupedBy(choice.groupBy),
        summary =
            alerts
                .filter { it.state in StateChoice.ACTIVE.states }
                .groupingBy { it.severity }
                .eachCount()
                .toSortedMap(),
        labelNames = alerts.distinctSorted { it.labels.keys },
        receivers = alerts.distinctSorted(Alert::receivers),
    )

private fun List<Alert>.distinctSorted(values: (Alert) -> Iterable<String>): List<String> =
    asSequence()
        .flatMap(values)
        .distinct()
        .sorted()
        .toList()
