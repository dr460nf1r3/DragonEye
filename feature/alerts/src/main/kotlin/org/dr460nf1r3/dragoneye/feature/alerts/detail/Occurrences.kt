package org.dr460nf1r3.dragoneye.feature.alerts.detail

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.AlertOccurrence
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The earlier times that an alert fired. */
@Immutable
internal sealed interface Occurrences {
    /** The profile has no relay, so nobody recorded them. */
    data object Unavailable : Occurrences

    data object Loading : Occurrences

    data class Failed(
        val error: StackError,
    ) : Occurrences

    data class Found(
        val list: List<AlertOccurrence>,
    ) : Occurrences
}
