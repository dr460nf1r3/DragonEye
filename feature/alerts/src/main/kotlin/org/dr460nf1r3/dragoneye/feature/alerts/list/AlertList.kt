package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.layout.MultiChoice
import org.dr460nf1r3.dragoneye.core.ui.layout.RefreshList
import org.dr460nf1r3.dragoneye.core.ui.layout.StayAtTop
import org.dr460nf1r3.dragoneye.core.ui.layout.gapAbove
import org.dr460nf1r3.dragoneye.core.ui.layout.itemMotion
import org.dr460nf1r3.dragoneye.core.ui.navigation.SharedElements
import org.dr460nf1r3.dragoneye.core.ui.navigation.sharedWith
import org.dr460nf1r3.dragoneye.core.ui.state.Emptiness
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyListState
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.isStale
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.feature.alerts.ChangeHaptic
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionEvent
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertAction
import org.dr460nf1r3.dragoneye.feature.alerts.action.isRunning
import org.dr460nf1r3.dragoneye.feature.alerts.component.AlertNotice
import org.dr460nf1r3.dragoneye.feature.alerts.component.longest
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertKey

private val EMPTY_HEIGHT = 360.dp

@Composable
internal fun AlertList(
    state: AlertListState.Content,
    running: ActionState,
    time: ShownTime,
    actions: AlertListActions,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
    sharedElements: SharedElements? = null,
) {
    val loaded = state.loaded
    val list = rememberLazyListState()
    ChangeHaptic(loaded, list)
    val hasAlerts = loaded.alerts.isNotEmpty()
    val hasHeader = loaded.problem != null || hasAlerts
    val itemGap = MaterialTheme.spacing.itemGap
    StayAtTop(list, hasHeader)
    RefreshList(
        isRefreshing = loaded.isRefreshing,
        onRefresh = actions.onRefresh,
        insets = insets,
        modifier = modifier,
        state = list,
    ) {
        if (hasHeader) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(itemGap)) {
                    AlertNotice(
                        loaded = loaded,
                        onRefresh = actions.onRefresh,
                        onSignIn = actions.links.common.onSignIn,
                    )
                    if (hasAlerts) Filters(state, actions.onChoose)
                }
            }
        }
        if (state.groups.isEmpty()) {
            item(key = "empty") {
                if (hasAlerts) {
                    NoMatch(onClear = { actions.onChoose(state.choice.withoutFilters()) })
                } else {
                    EmptyListState(Emptiness.ALERTS, loaded.time, Modifier.height(EMPTY_HEIGHT))
                }
            }
        }
        state.groups.forEach { group ->
            group(
                group = group,
                state = state,
                running = running,
                time = time,
                actions = actions,
                sharedElements = sharedElements,
            )
        }
    }
}

@Composable
private fun Filters(
    state: AlertListState.Content,
    onChoose: (ListChoice) -> Unit,
) {
    SeveritySummary(state = state, onToggle = { onChoose(state.choice.withSeverity(it)) })
    MultiChoice(
        options = StateChoice.entries,
        isChosen = state.choice::hasState,
        onToggle = { onChoose(state.choice.withState(it)) },
        isFilled = true,
    ) { stringResource(it.title) }
    MatcherChips(state.choice, onChoose)
}

private fun LazyListScope.group(
    group: AlertGroup,
    state: AlertListState.Content,
    running: ActionState,
    time: ShownTime,
    actions: AlertListActions,
    sharedElements: SharedElements?,
) {
    item(key = "group/${group.labels}", contentType = "group") {
        GroupHeading(
            group = group,
            choice = state.choice,
            onAcknowledge = { actions.onEvent(ActionEvent.Start(AlertAction.Acknowledge(it))) },
            onSilence = { actions.onEvent(ActionEvent.ChooseSilence(it)) },
            modifier = Modifier.itemMotion(this),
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
                    isStale = state.loaded.time.isStale,
                ),
            time = time,
            onOpen = { actions.onOpen(alert.fingerprint) },
            onAcknowledge = { actions.onEvent(ActionEvent.Start(AlertAction.Acknowledge(listOf(alert)))) },
            onSilence = { actions.onEvent(ActionEvent.ChooseSilence(listOf(alert))) },
            modifier =
                Modifier
                    .itemMotion(this)
                    .gapAbove(index, ListItemDefaults.SegmentedGap)
                    .sharedWith(sharedElements, AlertKey(alert.fingerprint.value)),
        )
    }
}

@Composable
private fun NoMatch(onClear: () -> Unit) {
    EmptyState(
        title = stringResource(R.string.alerts_no_match),
        explanation = stringResource(R.string.alerts_no_match_hint),
        modifier = Modifier.height(EMPTY_HEIGHT),
    ) {
        FirstButton(stringResource(R.string.alerts_clear_filters), onClear)
    }
}
