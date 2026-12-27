package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The phone did not delete a query. Two refusals with the same reason are different, so each one has a message. */
@Immutable
internal data class Refusal(
    val error: StackError,
    val number: Int,
)
