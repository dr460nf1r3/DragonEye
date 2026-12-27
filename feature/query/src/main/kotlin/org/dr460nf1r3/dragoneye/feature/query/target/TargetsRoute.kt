package org.dr460nf1r3.dragoneye.feature.query.target

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import org.dr460nf1r3.dragoneye.feature.query.listing.ListingActions
import org.dr460nf1r3.dragoneye.feature.query.navigation.TargetsKey

@Composable
internal fun TargetsRoute(
    key: TargetsKey,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TargetsViewModel = hiltViewModel<TargetsViewModel, TargetsViewModel.Factory> { it.create(key) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleStartEffect(Unit) {
        viewModel.retryProblem()
        onStopOrDispose {}
    }
    TargetsScreen(
        state = state,
        zone = deviceZone(),
        actions =
            TargetActions(
                list =
                    ListingActions(
                        onBack = onBack,
                        onSignIn = onSignIn,
                        onRefresh = viewModel::refresh,
                        onSearch = viewModel::search,
                        onClearFilter = viewModel::clearFilter,
                    ),
                onToggle = viewModel::toggle,
                onTogglePool = viewModel::togglePool,
            ),
        modifier = modifier,
    )
}
