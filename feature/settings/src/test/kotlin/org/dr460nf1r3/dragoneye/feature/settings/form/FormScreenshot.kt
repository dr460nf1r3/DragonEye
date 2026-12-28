package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.remember
import org.dr460nf1r3.dragoneye.feature.settings.onboarding.OnboardingStep
import org.dr460nf1r3.dragoneye.testing.screens.picture

internal fun captureForm(
    name: String,
    state: ProfileFormState,
    step: OnboardingStep? = null,
    relayToken: String = "",
) = picture(name) {
    ProfileFormScreen(
        state = state,
        actions = ProfileFormActions(onBack = {}),
        step = step,
        relayToken = remember { TextFieldState(relayToken) },
    )
}
