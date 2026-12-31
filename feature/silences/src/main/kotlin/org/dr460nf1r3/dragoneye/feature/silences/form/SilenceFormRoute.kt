package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.compose.material3.adaptive.navigation3.LocalListDetailSceneScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey

@Composable
internal fun SilenceFormRoute(
    key: SilenceFormKey,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onOpenAlert: (Fingerprint) -> Unit,
    onSaveTemplate: (SilenceTemplate) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SilenceFormViewModel =
        hiltViewModel<SilenceFormViewModel, SilenceFormViewModel.Factory> { it.create(key) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val currentOnBack by rememberUpdatedState(onBack)
    SideEffect(state is SilenceFormState.Undone) { if (state is SilenceFormState.Undone) currentOnBack() }
    SideEffect(state is SilenceFormState.Saved) {
        if (state is SilenceFormState.Saved) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
    }
    SilenceFormScreen(
        state = state,
        zone = deviceZone(),
        actions =
            SilenceFormActions(
                onChange = viewModel::change,
                onEndAfter = viewModel::endAfter,
                onSave = viewModel::save,
                onSaveTemplate = { viewModel.template?.let(onSaveTemplate) },
                onConfirm = viewModel::confirm,
                onCancel = viewModel::cancel,
                onUndo = viewModel::undo,
                onRetry = viewModel::retry,
                onSignIn = onSignIn,
                onDone = onBack,
                onOpenAlert = onOpenAlert,
            ),
        hasBackButton = LocalListDetailSceneScope.current == null,
        modifier = modifier,
    )
}
