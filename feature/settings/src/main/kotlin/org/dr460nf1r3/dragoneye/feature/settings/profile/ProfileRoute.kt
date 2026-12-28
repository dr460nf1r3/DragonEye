package org.dr460nf1r3.dragoneye.feature.settings.profile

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
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.feature.settings.login.Credentials
import org.dr460nf1r3.dragoneye.feature.settings.login.LoginState
import org.dr460nf1r3.dragoneye.feature.settings.login.about
import org.dr460nf1r3.dragoneye.feature.settings.offline.BackgroundRefreshViewModel

@Composable
internal fun ProfileRoute(
    id: String,
    login: LoginState,
    onSignIn: (Profile) -> Unit,
    onSubmit: (Profile, Credentials) -> Unit,
    onConsumeLogin: () -> Unit,
    onEdit: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel<ProfileViewModel, ProfileViewModel.Factory> { it.create(id) },
    background: BackgroundRefreshViewModel =
        hiltViewModel<BackgroundRefreshViewModel, BackgroundRefreshViewModel.Factory> { it.create(id) },
) {
    val refresh by background.state.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val profile = (state as? ProfileState.Content)?.profile
    val ownLogin = login.about(ProfileId(id))
    LeaveDeletedProfile(state, onBack)
    ConfirmLogin(ownLogin, onConsumeLogin)
    ProfileScreen(
        state = state,
        login = ownLogin,
        refresh = refresh,
        onRefreshChange = background::change,
        onAction = { action ->
            when (action) {
                ProfileAction.SignIn -> profile?.let(onSignIn)
                is ProfileAction.Submit -> profile?.let { onSubmit(it, action.credentials) }
                ProfileAction.SignOut -> viewModel.signOut()
                ProfileAction.Activate -> viewModel.activate()
                ProfileAction.Edit -> onEdit()
                ProfileAction.Delete -> viewModel.delete()
                ProfileAction.ReloadSources -> viewModel.reloadSources()
                is ProfileAction.ChoosePrometheus -> viewModel.choosePrometheus(action.uid)
                is ProfileAction.ChooseAlertmanager -> viewModel.chooseAlertmanager(action.uid)
                is ProfileAction.ChooseLoki -> viewModel.chooseLoki(action.uid)
            }
        },
        onBack = onBack.takeIf { LocalListDetailSceneScope.current == null },
        modifier = modifier,
    )
}

@Composable
private fun LeaveDeletedProfile(
    state: ProfileState,
    onBack: () -> Unit,
) {
    val currentOnBack by rememberUpdatedState(onBack)
    SideEffect(state is ProfileState.Deleted) {
        if (state is ProfileState.Deleted) currentOnBack()
    }
}

// The phone confirms a successful login once. The end of a failed login stays until the next attempt.
@Composable
private fun ConfirmLogin(
    login: LoginState,
    onConsume: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val currentOnConsume by rememberUpdatedState(onConsume)
    SideEffect(login) {
        if (login is LoginState.Ended && login.result == LoginResult.SignedIn) {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            currentOnConsume()
        }
    }
}
