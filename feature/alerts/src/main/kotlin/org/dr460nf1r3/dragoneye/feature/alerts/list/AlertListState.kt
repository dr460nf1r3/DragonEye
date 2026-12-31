package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.ACTIVE_STATES
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.accepts
import org.dr460nf1r3.dragoneye.core.alerts.activeBySeverity
import org.dr460nf1r3.dragoneye.core.alerts.groupedBy
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed
import org.dr460nf1r3.dragoneye.feature.alerts.feed.ListFeed
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.ShownAlerts

@Immutable
internal sealed interface AlertListState {
    data object Loading : AlertListState

    data object NoProfile : AlertListState

    data object NoAlertmanager : AlertListState

    data class Failed(
        val error: StackError,
    ) : AlertListState

    data class Content(
        /** All profiles in the order of the settings if the list [isTogether], and otherwise only the active one. */
        val parts: List<AlertPart>,
        val isTogether: Boolean,
        val choice: ListChoice,
        /** The active alerts of each severity, also the ones that the filter hides. */
        val summary: Map<AlertSeverity, Int>,
        /** The labels that at least one alert has. */
        val labelNames: List<String>,
        val receivers: List<String>,
        /** The keys of the selected rows. As long as there is one, a tap selects and does not open. */
        val selection: Set<String> = emptySet(),
    ) : AlertListState {
        val loaded: List<AlertFeed.State.Loaded> get() = parts.mapNotNull { it.state as? AlertFeed.State.Loaded }

        /** Null if the phone knows the alerts of no profile. The alerts are as old as the oldest ones. */
        val time: DataTime?
            get() =
                loaded.minOfOrNull { it.time.readAt }?.let { oldest ->
                    DataTime(oldest, isOutdated = loaded.any { it.time.isOutdated })
                }

        /** False if an alert can fire that is not in the list, because the phone does not know it. */
        val isComplete: Boolean
            get() = parts.all { it.state is AlertFeed.State.Loaded || it.state == AlertFeed.State.NoAlertmanager }
    }
}

internal fun ListFeed.State.toListState(choice: ListChoice): AlertListState =
    when (this) {
        is ListFeed.State.One -> state.toListState(choice)
        is ListFeed.State.Together -> toListState(choice)
    }

internal fun AlertFeed.State.toListState(choice: ListChoice): AlertListState =
    when (this) {
        AlertFeed.State.Loading -> AlertListState.Loading
        AlertFeed.State.NoProfile -> AlertListState.NoProfile
        AlertFeed.State.NoAlertmanager -> AlertListState.NoAlertmanager
        is AlertFeed.State.Failed -> AlertListState.Failed(error)
        is AlertFeed.State.Loaded -> contentOf(listOf(partOf(profile, this, choice)), choice, isTogether = false)
    }

// The first profile with an answer shows the list, and the headings say which ones still load.
private fun ListFeed.State.Together.toListState(choice: ListChoice): AlertListState =
    if (parts.all { it.state == AlertFeed.State.Loading }) {
        AlertListState.Loading
    } else {
        contentOf(parts.map { partOf(it.profile, it.state, choice) }, choice, isTogether = true)
    }

private fun partOf(
    profile: Profile,
    state: AlertFeed.State,
    choice: ListChoice,
): AlertPart {
    val alerts = (state as? AlertFeed.State.Loaded)?.alerts.orEmpty()
    return AlertPart(profile, state, alerts.filter(choice.filter::accepts).groupedBy(choice.groupBy))
}

private fun contentOf(
    parts: List<AlertPart>,
    choice: ListChoice,
    isTogether: Boolean,
): AlertListState.Content {
    val alerts = parts.flatMap { (it.state as? AlertFeed.State.Loaded)?.alerts.orEmpty() }
    return AlertListState.Content(
        parts = parts,
        isTogether = isTogether,
        choice = choice,
        summary = alerts.activeBySeverity(),
        labelNames = alerts.distinctSorted { it.labels.keys },
        receivers = alerts.distinctSorted(Alert::receivers),
    )
}

private fun List<Alert>.distinctSorted(values: (Alert) -> Iterable<String>): List<String> =
    asSequence()
        .flatMap(values)
        .distinct()
        .sorted()
        .toList()

/**
 * Null while the list has nothing to show, and for the alerts of all profiles. What the app does with the content
 * belongs to the active profile, which must not learn about the alerts of the others.
 */
internal fun AlertListState.shown(): ShownAlerts? =
    (this as? AlertListState.Content)?.takeUnless { it.isTogether }?.run {
        val alerts = parts.flatMap(AlertPart::groups).flatMap { it.alerts }
        ShownAlerts(active = alerts.count { it.state in ACTIVE_STATES }, filter = choice.filter)
    }
