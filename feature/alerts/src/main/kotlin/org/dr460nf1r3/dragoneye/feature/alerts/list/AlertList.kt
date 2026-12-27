package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionEvent
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertAction
import org.dr460nf1r3.dragoneye.feature.alerts.action.isRunning
import org.dr460nf1r3.dragoneye.feature.alerts.component.RefreshableList
import org.dr460nf1r3.dragoneye.feature.alerts.component.ShownTime
import org.dr460nf1r3.dragoneye.feature.alerts.component.StaleMessage
import org.dr460nf1r3.dragoneye.feature.alerts.component.isFontLarge
import org.dr460nf1r3.dragoneye.feature.alerts.component.longest

private val EMPTY_HEIGHT = 360.dp

@Composable
internal fun AlertList(
    state: AlertListState.Content,
    running: ActionState,
    time: ShownTime,
    actions: AlertListActions,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val loaded = state.loaded
    val hasAlerts = loaded.alerts.isNotEmpty()
    RefreshableList(
        isRefreshing = loaded.isRefreshing,
        onRefresh = actions.onRefresh,
        insets = insets,
        modifier = modifier,
    ) {
        if (loaded.problem != null) {
            item(key = "problem") {
                StaleMessage(
                    loaded = loaded,
                    time = time,
                    onRefresh = actions.onRefresh,
                    onSignIn = actions.links.onSignIn,
                )
            }
        }
        if (hasAlerts) {
            item(key = "summary") {
                SeveritySummary(
                    state = state,
                    onToggle = { actions.onChoose(state.choice.withSeverity(it)) },
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
            item(key = "states") { StateFilter(state.choice, actions.onChoose) }
            item(key = "filters") { MatcherChips(state.choice, actions.onChoose) }
        }
        if (state.groups.isEmpty()) {
            item(key = "empty") {
                NoAlerts(isFiltered = hasAlerts, onClear = { actions.onChoose(state.choice.withoutFilters()) })
            }
        }
        state.groups.forEach { group ->
            group(group = group, state = state, running = running, time = time, actions = actions)
        }
    }
}

private fun LazyListScope.group(
    group: AlertGroup,
    state: AlertListState.Content,
    running: ActionState,
    time: ShownTime,
    actions: AlertListActions,
) {
    item(key = "group/${group.labels}", contentType = "group") {
        GroupHeading(
            group = group,
            choice = state.choice,
            onAcknowledge = { actions.onEvent(ActionEvent.Start(AlertAction.Acknowledge(it))) },
            onSilence = { actions.onEvent(ActionEvent.ChooseSilence(it)) },
            modifier = Modifier.animateItem(),
        )
    }
    itemsIndexed(
        items = group.alerts,
        key = { _, alert -> alert.fingerprint.value },
        contentType = { _, _ -> "alert" },
    ) { index, alert ->
        SwipeableAlertRow(
            row =
                AlertRowState(
                    alert = alert,
                    silence = alert.silencedBy.mapNotNull(state.loaded.silences::get).longest(),
                    shared = state.choice.groupBy,
                    index = index,
                    count = group.alerts.size,
                    isRunning = running.isRunning(alert),
                ),
            time = time,
            onOpen = { actions.onOpen(alert.fingerprint) },
            onAcknowledge = { actions.onEvent(ActionEvent.Start(AlertAction.Acknowledge(listOf(alert)))) },
            onSilence = { actions.onEvent(ActionEvent.ChooseSilence(listOf(alert))) },
            modifier = Modifier.animateItem(),
        )
    }
}

// A ButtonGroup cannot put its buttons in two rows, and with a large font they do not fit in one.
@Composable
private fun StateFilter(
    choice: ListChoice,
    onChoose: (ListChoice) -> Unit,
) {
    val titles = StateChoice.entries.map { it to stringResource(it.title) }
    if (isFontLarge) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            titles.forEach { (state, title) ->
                ToggleButton(choice.hasState(state), onCheckedChange = { onChoose(choice.withState(state)) }) {
                    Text(title)
                }
            }
        }
    } else {
        ButtonGroup(
            overflowIndicator = { menu -> ButtonGroupDefaults.OverflowIndicator(menu) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            titles.forEach { (state, title) ->
                toggleableItem(
                    checked = choice.hasState(state),
                    label = title,
                    onCheckedChange = { onChoose(choice.withState(state)) },
                    weight = 1f,
                )
            }
        }
    }
}

@Composable
private fun NoAlerts(
    isFiltered: Boolean,
    onClear: () -> Unit,
) {
    val modifier = Modifier.height(EMPTY_HEIGHT)
    if (isFiltered) {
        EmptyState(
            title = stringResource(R.string.alerts_no_match),
            explanation = stringResource(R.string.alerts_no_match_hint),
            modifier = modifier,
        ) {
            Button(onClick = onClear) { Text(stringResource(R.string.alerts_clear_filters)) }
        }
    } else {
        EmptyState(
            title = stringResource(R.string.alerts_none),
            explanation = stringResource(R.string.alerts_none_hint),
            severity = Severity.OK,
            modifier = modifier,
        )
    }
}
