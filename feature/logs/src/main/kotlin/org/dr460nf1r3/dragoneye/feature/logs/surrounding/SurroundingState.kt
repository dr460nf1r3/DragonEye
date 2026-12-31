package org.dr460nf1r3.dragoneye.feature.logs.surrounding

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.logs.surrounding.LinePlace
import org.dr460nf1r3.dragoneye.core.logs.surrounding.SurroundingResult
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.time.Instant

@Immutable
internal data class SurroundingState(
    val place: LinePlace,
    /** The rows leave out the date of this day. */
    val openedAt: Instant,
    /** Each start of the screen has another one, also after Android ended the app. */
    val visit: String,
    val result: SurroundingResult = SurroundingResult(),
    val isWrapped: Boolean = true,
)

/** Without a session there is no answer, and the screen then offers the login. */
internal fun SurroundingState.signedOut(): SurroundingState =
    if (result == SurroundingResult()) copy(result = SurroundingResult(problem = StackError.SignedOut)) else this
