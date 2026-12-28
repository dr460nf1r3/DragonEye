package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.navigation3.LocalListDetailSceneScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenColumn
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.SetupTags
import org.dr460nf1r3.dragoneye.feature.settings.login.clearSecret
import org.dr460nf1r3.dragoneye.feature.settings.onboarding.OnboardingStep
import org.dr460nf1r3.dragoneye.feature.settings.onboarding.StepMark
import org.dr460nf1r3.dragoneye.feature.settings.relay.RelayFields

@Composable
internal fun ProfileFormRoute(
    id: String?,
    onBack: () -> Unit,
    onAdd: (Profile) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileFormViewModel =
        hiltViewModel<ProfileFormViewModel, ProfileFormViewModel.Factory> { it.create(id) },
    step: OnboardingStep? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)
    val currentOnAdd by rememberUpdatedState(onAdd)
    SideEffect(state) {
        (state as? ProfileFormState.Saved)?.let { if (it.isNew) currentOnAdd(it.profile) else currentOnBack() }
    }
    ProfileFormScreen(
        state = state,
        actions =
            ProfileFormActions(
                onChange = viewModel::change,
                onSave = viewModel::save,
                onSkipRelay = viewModel::skipRelay,
                onContinue = viewModel::continueSave,
                onBack = onBack.takeIf { LocalListDetailSceneScope.current == null },
            ),
        modifier = modifier,
        step = step,
    )
}

/**
 * The [step] is null outside of the onboarding. The token of the relay is not saveable, so Android never writes it to
 * the saved state. The field keeps it until the app saved it, the relay refused it or the user
 * changes the address of the relay.
 */
@Composable
internal fun ProfileFormScreen(
    state: ProfileFormState,
    actions: ProfileFormActions,
    modifier: Modifier = Modifier,
    step: OnboardingStep? = null,
) {
    val relayToken = remember { TextFieldState() }
    SideEffect(state) { if (state.hasUsedToken) relayToken.clearSecret() }
    val isNew = (state as? ProfileFormState.Editing)?.isNew ?: true
    Scaffold(
        topBar = {
            ScreenTopBar(
                title = stringResource(if (isNew) R.string.settings_add_profile else R.string.settings_edit),
                scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(),
                onBack = actions.onBack,
            ) { step?.let { StepMark(it) } }
        },
        modifier = modifier.imePadding(),
    ) { insets ->
        when (state) {
            ProfileFormState.Loading, is ProfileFormState.Saved -> {
                LoadingState(Modifier.padding(insets))
            }

            is ProfileFormState.AskLocalNetwork -> {
                LoadingState(Modifier.padding(insets))
                LocalNetworkDialog(host = state.host, onAnswer = actions.onContinue)
            }

            is ProfileFormState.Editing -> {
                FormContent(state = state, relayToken = relayToken, insets = insets, actions = actions)
            }
        }
    }
}

@Composable
private fun FormContent(
    state: ProfileFormState.Editing,
    relayToken: TextFieldState,
    insets: PaddingValues,
    actions: ProfileFormActions,
    modifier: Modifier = Modifier,
) {
    val save = { actions.onSave(relayToken.text.toString()) }
    ScreenColumn(insets, modifier, gap = MaterialTheme.spacing.sectionGap) {
        state.storageProblem?.let { ErrorCard(error = it, onRetry = save, onSignIn = {}) }
        AddressFields(state, actions.onChange)
        RelayFields(
            state = state,
            token = relayToken,
            onChangeUrl = { url ->
                relayToken.clearSecret()
                actions.onChange(state.form.copy(relayUrl = url))
            },
            onSave = save,
            onSkip = actions.onSkipRelay,
        )
        SilenceRulesFields(state, onChange = { actions.onChange(state.form.copy(silences = it)) })
        CertificateSwitch(
            isTrusted = state.form.areUserCertificatesTrusted,
            onChange = { actions.onChange(state.form.copy(areUserCertificatesTrusted = it)) },
        )
        Button(
            onClick = save,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = ButtonDefaults.MediumContainerHeight)
                    .testTag(SetupTags.PROFILE_SAVE),
        ) {
            Text(
                text = stringResource(if (state.isNew) R.string.settings_save_new else R.string.settings_save),
                style = MaterialTheme.typography.labelLargeEmphasized,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun ProfileFormScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        ProfileFormScreen(
            state = ProfileFormState.Editing(ProfileForm(name = "Home"), isNew = true),
            actions = ProfileFormActions(onBack = {}),
        )
    }
}
