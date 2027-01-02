package org.dr460nf1r3.dragoneye.feature.assistant.overview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.feature.assistant.setup.ConnectRoute

/** The settings of the assistant, or its setup while it is off. */
@Composable
internal fun AssistantRoute(
    onBack: () -> Unit,
    onEditConnection: (ConnectionId) -> Unit,
    onEditInstructions: () -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AssistantViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    if (state == AssistantState.Off) {
        ConnectRoute(id = null, onBack = onBack, modifier = modifier)
    } else {
        AssistantScreen(
            state = state,
            actions =
                AssistantActions(
                    onBack = onBack,
                    onEditConnection = onEditConnection,
                    onTurnOff = viewModel::turnOff,
                    onDeleteConnection = viewModel::deleteConnection,
                    onChooseAccess = viewModel::choose,
                    onInvestigate = viewModel::investigate,
                    onOpenNotifications = onOpenNotifications,
                    onEditInstructions = onEditInstructions,
                    onKeepChats = viewModel::keepChats,
                    onDeleteChats = viewModel::deleteChats,
                    onForgetNotice = viewModel::forgetNotice,
                ),
            modifier = modifier,
        )
    }
}
