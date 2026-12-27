package org.dr460nf1r3.dragoneye.feature.settings.form

import org.dr460nf1r3.dragoneye.feature.settings.captureScreen

internal fun captureForm(
    name: String,
    state: ProfileFormState,
) = captureScreen(name) {
    ProfileFormScreen(state = state, onChange = {}, onSave = {}, onSkipRelay = {}, onBack = {})
}
