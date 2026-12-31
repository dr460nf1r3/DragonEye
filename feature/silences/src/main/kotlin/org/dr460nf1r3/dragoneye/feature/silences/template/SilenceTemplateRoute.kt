package org.dr460nf1r3.dragoneye.feature.silences.template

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
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceTemplateKey

/** The screen closes after the save. */
@Composable
internal fun SilenceTemplateRoute(
    key: SilenceTemplateKey,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SilenceTemplateViewModel =
        hiltViewModel<SilenceTemplateViewModel, SilenceTemplateViewModel.Factory> { it.create(key) },
) {
    val currentOnBack by rememberUpdatedState(onBack)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    SideEffect(state.isSaved) {
        if (state.isSaved) {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            currentOnBack()
        }
    }
    SilenceTemplateScreen(
        state = state,
        actions =
            SilenceTemplateActions(
                onChange = viewModel::change,
                onSave = viewModel::save,
                onSignIn = onSignIn,
                onBack = onBack,
            ),
        hasBackButton = LocalListDetailSceneScope.current == null,
        modifier = modifier,
    )
}
