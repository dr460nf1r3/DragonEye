package org.dr460nf1r3.dragoneye.feature.settings.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.ui.button.MainButton
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.button.mainButtonSize
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.SetupTags
import org.dr460nf1r3.dragoneye.feature.settings.backup.RestoreSheet
import org.dr460nf1r3.dragoneye.feature.settings.backup.RestoreViewModel
import org.dr460nf1r3.dragoneye.feature.settings.backup.actions
import org.dr460nf1r3.dragoneye.feature.settings.backup.rememberFilePicker
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** The [onLeave] ends the onboarding, because a restored app needs none of its answers. */
@Composable
internal fun WelcomeRoute(
    onStart: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
    restore: RestoreViewModel = hiltViewModel(),
) {
    val state by restore.state.collectAsStateWithLifecycle()
    val chooseBackup = rememberFilePicker(onChoose = restore::read, onNoPicker = restore::reportNoPicker)
    val leave by rememberUpdatedState(onLeave)
    SideEffect(state.hasNewProfiles) { if (state.hasNewProfiles) leave() }
    WelcomeScreen(onStart = onStart, onRestore = chooseBackup, modifier = modifier)
    state.page?.let { page ->
        RestoreSheet(page, restore.actions(chooseBackup), restore::close)
    }
}

@Composable
internal fun WelcomeScreen(
    onStart: () -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OnboardingPage(
        step = OnboardingStep.WELCOME,
        icon = painterResource(Icons.drawable.ui_eye),
        title = stringResource(R.string.settings_welcome),
        explanation = stringResource(R.string.settings_welcome_hint),
        modifier = modifier,
    ) {
        MainButton(stringResource(R.string.settings_welcome_start), onStart, Modifier.testTag(SetupTags.WELCOME_START))
        SecondButton(stringResource(R.string.settings_restore), onRestore, Modifier.mainButtonSize())
    }
}

@PreviewLightDark
@Composable
private fun WelcomeScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) { WelcomeScreen(onStart = {}, onRestore = {}) }
}
