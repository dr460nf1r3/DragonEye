package org.dr460nf1r3.dragoneye.feature.notifications.overview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import org.dr460nf1r3.dragoneye.feature.notifications.permission.rememberPermissionRequest

@Composable
internal fun NotificationSettingsRoute(
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NotificationSettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val request = rememberPermissionRequest()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    NotificationsScreen(
        state = state,
        permission = request.permission,
        zone = deviceZone(),
        actions =
            NotificationSettingsActions(
                onBack = onBack,
                onEditProfile = onEditProfile,
                onAskPermission = request.ask,
                onRegisterAgain = viewModel::registerAgain,
                onChoose = viewModel::choose,
                onChooseDistributor = viewModel::chooseDistributor,
                onChoosePeriod = viewModel::choosePeriod,
                onReloadReceivers = viewModel::refresh,
                onChooseAllReceivers = viewModel::chooseAllReceivers,
                onToggleReceiver = viewModel::toggleReceiver,
                onChangeMatchers = viewModel::changeMatchers,
                onChangeRules = viewModel::changeRules,
                onForgetProblem = viewModel::forgetProblem,
            ),
        modifier = modifier,
    )
}
