package org.dr460nf1r3.dragoneye.feature.alerts.summary

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.currentMinute
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionFeedback
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertLinks
import java.time.Instant

/**
 * The [alerts] on the screen of another feature: a row for each one, which opens its detail, and the actions if it is
 * only one. A row has the state of the alert in the list of the server. Put an [AlertSummaryFeedback] on the same
 * screen, outside of its list.
 */
@Composable
fun AlertSummary(
    alerts: SummarizedAlerts,
    links: AlertLinks,
    modifier: Modifier = Modifier,
) {
    AlertSummary(
        viewModel = hiltViewModel<AlertSummaryViewModel>(),
        alerts = alerts,
        links = links,
        modifier = modifier,
    )
}

@Composable
internal fun AlertSummary(
    viewModel: AlertSummaryViewModel,
    alerts: SummarizedAlerts,
    links: AlertLinks,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val running by viewModel.actions.collectAsStateWithLifecycle()
    SummaryRows(
        alerts = alerts,
        state = state,
        running = running,
        links = links,
        onRefresh = viewModel::refresh,
        onEvent = viewModel::handle,
        modifier = modifier,
    )
}

/** The sheet, the question and the result of the actions of an [AlertSummary], also while its rows are not visible. */
@Composable
fun AlertSummaryFeedback(
    snackbars: SnackbarHostState,
    links: AlertLinks,
) {
    AlertSummaryFeedback(viewModel = hiltViewModel<AlertSummaryViewModel>(), snackbars = snackbars, links = links)
}

@Composable
internal fun AlertSummaryFeedback(
    viewModel: AlertSummaryViewModel,
    snackbars: SnackbarHostState,
    links: AlertLinks,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val running by viewModel.actions.collectAsStateWithLifecycle()
    ActionFeedback(
        state = running,
        snackbars = snackbars,
        time = state.shownTime(now = currentMinute()),
        onEvent = viewModel::handle,
        onSignIn = links.onOpenProfile,
        onEditNewSilence = links.onEditNewSilence,
    )
}

@Composable
@ReadOnlyComposable
internal fun AlertFeed.State.shownTime(now: Instant): ShownTime =
    ShownTime(now = (this as? AlertFeed.State.Loaded)?.now ?: now, zone = deviceZone())
