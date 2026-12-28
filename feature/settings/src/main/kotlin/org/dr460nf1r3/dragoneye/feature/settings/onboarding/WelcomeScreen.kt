package org.dr460nf1r3.dragoneye.feature.settings.onboarding

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.SetupTags
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

@Composable
@NonRestartableComposable
internal fun WelcomeRoute(
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WelcomeScreen(onStart = onStart, modifier = modifier)
}

@Composable
internal fun WelcomeScreen(
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OnboardingPage(
        step = OnboardingStep.WELCOME,
        icon = painterResource(Icons.drawable.ui_eye),
        title = stringResource(R.string.settings_welcome),
        explanation = stringResource(R.string.settings_welcome_hint),
        modifier = modifier,
    ) {
        PageButton(onStart, Modifier.testTag(SetupTags.WELCOME_START)) {
            Text(stringResource(R.string.settings_welcome_start))
        }
    }
}

@PreviewLightDark
@Composable
private fun WelcomeScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) { WelcomeScreen(onStart = {}) }
}
