package org.dr460nf1r3.dragoneye.feature.settings.form

import org.dr460nf1r3.dragoneye.testing.screens.picture

internal fun captureForm(
    name: String,
    state: ProfileFormState,
) = picture(name) {
    ProfileFormScreen(state = state, onChange = {}, onSave = {}, onSkipRelay = {}, onBack = {})
}
