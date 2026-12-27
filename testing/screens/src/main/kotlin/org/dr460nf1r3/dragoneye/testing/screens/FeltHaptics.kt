package org.dr460nf1r3.dragoneye.testing.screens

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/** Stands for `LocalHapticFeedback`, the only way of the app to a haptic, and keeps what the user would feel. */
class FeltHaptics : HapticFeedback {
    private val types = mutableListOf<HapticFeedbackType>()
    val felt: List<HapticFeedbackType> get() = types

    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        types += hapticFeedbackType
    }
}
