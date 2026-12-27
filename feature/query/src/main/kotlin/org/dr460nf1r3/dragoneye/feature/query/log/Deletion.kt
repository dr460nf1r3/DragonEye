package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError

/** A query that the user deleted and can take back. */
@Immutable
internal data class Deletion(
    val profile: ProfileId,
    val query: LoggedQuery,
    /** Why the last undo failed. */
    val problem: StackError? = null,
    /** The undos that failed. Each of them has a message, also if the reason is the same. */
    val attempts: Int = 0,
)
