package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd

/** Does what the user does in the form. */
internal fun ProfileFormViewModel.save(relayToken: String) {
    this.relayToken.setTextAndPlaceCursorAtEnd(relayToken)
    save()
}
