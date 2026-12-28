package org.dr460nf1r3.dragoneye.feature.settings.form

import org.dr460nf1r3.dragoneye.feature.settings.onboarding.OnboardingStep
import org.dr460nf1r3.dragoneye.testing.screens.picture

internal fun captureForm(
    name: String,
    state: ProfileFormState,
    step: OnboardingStep? = null,
) = picture(name) {
    ProfileFormScreen(state = state, actions = ProfileFormActions(onBack = {}), step = step)
}
