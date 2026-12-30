package org.dr460nf1r3.dragoneye.core.ui.input

import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable

/** What is around the text of a field. The [problem] takes the place of the [hint]. */
@Immutable
internal data class InputParts(
    val lineLimits: TextFieldLineLimits,
    val isEnabled: Boolean = true,
    val label: String? = null,
    val placeholder: String? = null,
    val hint: String? = null,
    val problem: String? = null,
    /** Without it, the caller shows the problem in another place. */
    val hasRoomForProblem: Boolean = true,
    val leadingIcon: (@Composable () -> Unit)? = null,
    val action: InputAction? = null,
) {
    val isError: Boolean get() = problem != null
}
