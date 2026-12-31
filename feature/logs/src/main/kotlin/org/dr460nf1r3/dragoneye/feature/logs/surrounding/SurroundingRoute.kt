package org.dr460nf1r3.dragoneye.feature.logs.surrounding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsLinks
import org.dr460nf1r3.dragoneye.feature.logs.navigation.SurroundingKey

@Composable
internal fun SurroundingRoute(
    key: SurroundingKey,
    onBack: () -> Unit,
    links: LogsLinks,
    isSignedOut: Boolean,
    modifier: Modifier = Modifier,
    viewModel: SurroundingViewModel =
        hiltViewModel<SurroundingViewModel, SurroundingViewModel.Factory> { it.create(key) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SurroundingScreen(
        state = if (isSignedOut) state.signedOut() else state,
        zone = deviceZone(),
        actions =
            SurroundingActions(
                onBack = onBack,
                onRetry = viewModel::retry,
                onSignIn = links.common.onSignIn,
                onLoad = viewModel::load,
                onOpenLogs = links.onOpenLogs,
            ),
        modifier = modifier,
    )
}
