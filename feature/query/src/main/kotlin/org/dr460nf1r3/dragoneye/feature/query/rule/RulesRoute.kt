package org.dr460nf1r3.dragoneye.feature.query.rule

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import org.dr460nf1r3.dragoneye.feature.query.listing.ListingActions
import org.dr460nf1r3.dragoneye.feature.query.navigation.RulesKey

@Composable
internal fun RulesRoute(
    key: RulesKey,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onOpenConsole: (ConsoleQuery) -> Unit,
    onOpenAlerts: (List<LabelMatcher>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RulesViewModel = hiltViewModel<RulesViewModel, RulesViewModel.Factory> { it.create(key) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleStartEffect(Unit) {
        viewModel.retryProblem()
        onStopOrDispose {}
    }
    val list =
        ListingActions(
            onRefresh = viewModel::refresh,
            onSearch = viewModel::search,
            onClearFilter = viewModel::clearFilter,
            onBack = onBack,
            onSignIn = onSignIn,
        )
    RulesScreen(
        state = state,
        zone = deviceZone(),
        actions =
            RuleActions(
                list = list,
                onToggleState = viewModel::toggle,
                onToggleHealth = viewModel::toggle,
                onOpenConsole = onOpenConsole,
                onOpenAlerts = onOpenAlerts,
            ),
        modifier = modifier,
    )
}
