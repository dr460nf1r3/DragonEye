package org.dr460nf1r3.dragoneye.feature.assistant.setup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
internal fun ConnectRoute(
    id: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ConnectViewModel = hiltViewModel<ConnectViewModel, ConnectViewModel.Factory> { it.create(id) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)
    SideEffect(state) { if (state == ConnectState.Saved) currentOnBack() }
    ConnectScreen(
        state = state,
        key = viewModel.key,
        actions =
            ConnectActions(
                onBack = onBack,
                onChange = viewModel::change,
                onOffer = viewModel::offer,
                onOpenModels = viewModel::openModels,
                onDismiss = viewModel::dismiss,
                onCheck = viewModel::check,
                onContinue = viewModel::continueAfterQuestion,
                onConfirm = viewModel::confirm,
            ),
        modifier = modifier,
    )
}
