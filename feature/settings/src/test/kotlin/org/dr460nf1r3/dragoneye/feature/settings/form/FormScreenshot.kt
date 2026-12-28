package org.dr460nf1r3.dragoneye.feature.settings.form

import org.dr460nf1r3.dragoneye.feature.settings.captureScreen
import org.dr460nf1r3.dragoneye.feature.settings.onboarding.OnboardingStep

internal fun captureForm(
    name: String,
    state: ProfileFormState,
    step: OnboardingStep? = null,
) = captureScreen(name) {
    ProfileFormScreen(state = state, onChange = {}, onSave = {}, onSkipRelay = {}, onBack = {}, step = step)
}
