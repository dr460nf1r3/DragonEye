package org.dr460nf1r3.dragoneye.feature.assistant.instructions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
internal fun InstructionsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InstructionsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)
    SideEffect(state) { if (state == InstructionsState.Saved) currentOnBack() }
    InstructionsScreen(
        state = state,
        actions =
            InstructionsActions(
                onBack = onBack,
                onChange = viewModel::change,
                onSave = viewModel::save,
                onRestore = viewModel::restoreDefault,
            ),
        modifier = modifier,
    )
}
