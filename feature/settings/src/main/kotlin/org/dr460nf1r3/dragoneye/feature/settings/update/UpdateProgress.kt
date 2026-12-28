package org.dr460nf1r3.dragoneye.feature.settings.update

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.update.CheckFailure

/** What came of the last tap of the user. */
@Immutable
data class UpdateProgress(
    val isChecking: Boolean = false,
    val failure: CheckFailure? = null,
    val isSaveFailed: Boolean = false,
)
