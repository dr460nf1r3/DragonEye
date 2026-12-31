package org.dr460nf1r3.dragoneye.feature.assistant.instructions

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.StackError

@Immutable
internal sealed interface InstructionsState {
    data object Loading : InstructionsState

    data object Saved : InstructionsState

    data class Editing(
        val text: String,
        /** What the app always adds. The user can read it and not change it. */
        val rules: String,
        val isDefault: Boolean,
        val problem: StackError? = null,
    ) : InstructionsState
}
