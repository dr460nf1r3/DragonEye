package org.dr460nf1r3.dragoneye.feature.silences.list

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceChange
import java.time.Instant

/** The result of an action, which the screen shows once. */
@Immutable
internal sealed interface SilenceNotice {
    /** Null if there is nothing to undo. */
    val change: SilenceChange?

    data class Extended(
        val end: Instant,
        override val change: SilenceChange,
    ) : SilenceNotice

    data class Ended(
        override val change: SilenceChange,
    ) : SilenceNotice

    data class Failed(
        val error: StackError,
        val refused: RefusedChange,
    ) : SilenceNotice {
        override val change: SilenceChange? = null
    }
}
