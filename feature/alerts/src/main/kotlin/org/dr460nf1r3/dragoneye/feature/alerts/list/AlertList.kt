package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.layout.FLOATING_BAR_HEIGHT
import org.dr460nf1r3.dragoneye.core.ui.layout.MultiChoice
import org.dr460nf1r3.dragoneye.core.ui.layout.RefreshList
import org.dr460nf1r3.dragoneye.core.ui.layout.StayAtTop
import org.dr460nf1r3.dragoneye.core.ui.navigation.SharedElements
import org.dr460nf1r3.dragoneye.core.ui.state.Emptiness
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyListState
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.feature.alerts.ChangeHaptic
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.component.AlertNotice
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed

private val EMPTY_HEIGHT = 360.dp

private val AlertListState.Content.toolbarHeight: Dp get() = if (selection.isEmpty()) 0.dp else FLOATING_BAR_HEIGHT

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
    val list = rememberLazyListState()
    ChangeHaptic(state, list)
    val hasAlerts = state.loaded.any { it.alerts.isNotEmpty() }
    val problem = state.loaded.singleOrNull()?.takeIf { !state.isTogether && it.problem != null }
    val isKnownToBeEmpty = state.isTogether && state.isComplete && !hasAlerts
    val hasHeader = problem != null || hasAlerts || isKnownToBeEmpty
    StayAtTop(list, hasHeader)
    RefreshList(
        isRefreshing = state.loaded.any { it.isRefreshing },
        onRefresh = actions.onRefresh,
        insets = insets,
        buttonHeight = state.toolbarHeight,
        modifier = modifier,
        state = list,
    ) {
        if (hasHeader) {
            item(key = "header") {
                Header(state = state, problem = problem, hasAlerts = hasAlerts, actions = actions)
            }
        }
        val rows = AlertRows(state = state, running = running, time = time, actions = actions, shared = sharedElements)
        state.parts.forEach { part -> if (state.isTogether) profile(part, rows) else groups(part, rows) }
        if (state.parts.all { it.groups.isEmpty() } && (hasAlerts || !state.isTogether)) {
            item(key = "empty") { Empty(state, hasAlerts, actions.onChoose) }
        }
    }
}

@Composable
private fun Header(
    state: AlertListState.Content,
    problem: AlertFeed.State.Loaded?,
    hasAlerts: Boolean,
    actions: AlertListActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
        problem?.let { loaded ->
            AlertNotice(
                loaded = loaded,
                onRefresh = actions.onRefresh,
                onSignIn = { actions.links.onOpenProfile(loaded.profile.id) },
            )
        }
        if (hasAlerts) {
            Filters(state, actions.onChoose)
        } else if (state.isTogether) {
            Summary(state, actions.onChoose)
        }
    }
}

@Composable
private fun Empty(
    state: AlertListState.Content,
    hasAlerts: Boolean,
    onChoose: (ListChoice) -> Unit,
) {
    val time = state.time
    if (hasAlerts) {
        NoMatch(onClear = { onChoose(state.choice.withoutFilters()) })
    } else if (time != null) {
        EmptyListState(Emptiness.ALERTS, time, Modifier.height(EMPTY_HEIGHT))
    }
}

@Composable
private fun Filters(
    state: AlertListState.Content,
    onChoose: (ListChoice) -> Unit,
) {
    Summary(state, onChoose)
    MultiChoice(
        options = StateChoice.entries,
        isChosen = state.choice::hasState,
        onToggle = { onChoose(state.choice.withState(it)) },
        isFilled = true,
    ) { stringResource(it.title) }
    MatcherChips(state.choice, onChoose)
}

@Composable
private fun Summary(
    state: AlertListState.Content,
    onChoose: (ListChoice) -> Unit,
) {
    SeveritySummary(state = state, onToggle = { onChoose(state.choice.withSeverity(it)) })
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
