package org.dr460nf1r3.dragoneye.feature.history.timeline

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import org.dr460nf1r3.dragoneye.feature.history.navigation.HistoryKey

@Composable
internal fun HistoryRoute(
    key: HistoryKey,
    onBack: () -> Unit,
    common: CommonLinks,
    onOpenAlert: (Fingerprint) -> Unit,
    onOpenHistory: (Fingerprint) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = hiltViewModel<HistoryViewModel, HistoryViewModel.Factory> { it.create(key) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HistoryScreen(
        state = state,
        zone = deviceZone(),
        isOneAlert = key.fingerprint != null,
        actions =
            HistoryActions(
                onBack = onBack,
                common = common,
                onRefresh = viewModel::refresh,
                onLoadMore = viewModel::loadMore,
                onShow = viewModel::show,
                onAdd = viewModel::add,
                onRemove = viewModel::remove,
                onOpenAlert = onOpenAlert,
                onOpenHistory = onOpenHistory,
            ),
        modifier = modifier,
    )
}
