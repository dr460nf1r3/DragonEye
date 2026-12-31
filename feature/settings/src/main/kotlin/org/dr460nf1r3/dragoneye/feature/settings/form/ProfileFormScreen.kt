package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import org.dr460nf1r3.dragoneye.core.ui.button.MainButton
import org.dr460nf1r3.dragoneye.core.ui.choice.CertificateSwitch
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenColumn
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.layout.barScroll
import org.dr460nf1r3.dragoneye.core.ui.layout.rememberBarScroll
import org.dr460nf1r3.dragoneye.core.ui.permission.LocalNetworkDialog
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.SetupTags
import org.dr460nf1r3.dragoneye.feature.settings.onboarding.OnboardingStep
import org.dr460nf1r3.dragoneye.feature.settings.onboarding.StepMark
import org.dr460nf1r3.dragoneye.feature.settings.relay.RelayFields
import org.dr460nf1r3.dragoneye.feature.settings.relay.TokenField
import org.dr460nf1r3.dragoneye.feature.settings.relay.tokenField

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
        relayToken = viewModel.relayToken,
    )
}

/** The [step] is null outside of the onboarding. */
@Composable
internal fun ProfileFormScreen(
    state: ProfileFormState,
    actions: ProfileFormActions,
    modifier: Modifier = Modifier,
    step: OnboardingStep? = null,
    relayToken: TextFieldState = remember { TextFieldState() },
) {
    val isNew = (state as? ProfileFormState.Editing)?.isNew ?: true
    val scroll = rememberBarScroll()
    Scaffold(
        topBar = {
            ScreenTopBar(
                title = stringResource(if (isNew) R.string.settings_add_profile else R.string.settings_edit),
                scroll = scroll,
                onBack = actions.onBack,
                content = { step?.let { StepMark(it) } },
            )
        },
        modifier = modifier.barScroll(scroll).imePadding(),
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
    ScreenColumn(insets, modifier, gap = MaterialTheme.spacing.sectionGap) {
        state.storageProblem?.let { ErrorCard(error = it, onRetry = actions.onSave, onSignIn = {}) }
        AddressFields(state, actions.onChange)
        RelayFields(
            state = state,
            token = relayToken,
            onChangeUrl = { actions.onChange(state.form.copy(relayUrl = it)) },
            onSave = actions.onSave,
            onSkip = actions.onSkipRelay,
        )
        SilenceRulesFields(state, onChange = { actions.onChange(state.form.copy(silences = it)) })
        CertificateSwitch(
            isTrusted = state.form.areUserCertificatesTrusted,
            onChange = { actions.onChange(state.form.copy(areUserCertificatesTrusted = it)) },
            warning = stringResource(R.string.settings_certificates_warning_text),
            switchModifier = Modifier.testTag(SetupTags.PROFILE_USER_CERTIFICATES),
        )
        MainButton(
            text = stringResource(if (state.isNew) R.string.settings_save_new else R.string.settings_save),
            onClick = actions.onSave,
            modifier = Modifier.testTag(SetupTags.PROFILE_SAVE),
            isEnabled = state.relay.tokenField(relayToken) != TokenField.ENTER_AGAIN,
        )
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
