package org.dr460nf1r3.dragoneye.feature.settings.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.button.mainButtonSize
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.SetupTags
import org.dr460nf1r3.dragoneye.feature.settings.update.UpdateViewModel
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

@Composable
internal fun UpdateQuestionRoute(
    onBack: () -> Unit,
    onAnswer: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: UpdateViewModel = hiltViewModel(),
) {
    UpdateQuestionScreen(
        onBack = onBack,
        onChoose = { isOn ->
            viewModel.choose(isOn)
            onAnswer()
        },
        modifier = modifier,
    )
}

/** Both answers are equally easy to see, because the app works the same with each of them. */
@Composable
internal fun UpdateQuestionScreen(
    onBack: () -> Unit,
    onChoose: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    OnboardingPage(
        step = OnboardingStep.UPDATES,
        icon = painterResource(Icons.drawable.ui_browser),
        title = stringResource(R.string.settings_updates_question),
        explanation = stringResource(R.string.settings_updates_explanation),
        modifier = modifier,
        onBack = onBack,
    ) {
        val size = Modifier.mainButtonSize()
        SecondButton(stringResource(R.string.settings_updates_turn_on), onClick = { onChoose(true) }, modifier = size)
        SecondButton(
            text = stringResource(R.string.settings_not_now),
            onClick = { onChoose(false) },
            modifier = size.testTag(SetupTags.UPDATES_DECLINE),
        )
    }
}

@PreviewLightDark
@Composable
private fun UpdateQuestionScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) { UpdateQuestionScreen(onBack = {}, onChoose = {}) }
}
