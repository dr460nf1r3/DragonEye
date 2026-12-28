package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.ProfileId

@Immutable
internal sealed interface QueryLogState {
    data object Loading : QueryLogState

    data object NoProfile : QueryLogState

    /** The queries belong to a user, so they are only there with a session. */
    data object SignedOut : QueryLogState

    data class Content(
        val profile: ProfileId,
        val past: List<LoggedQuery.Past>,
        val saved: List<LoggedQuery.Saved>,
        /** The last deletion, until its message is gone. */
        val deletion: Deletion? = null,
        /** Until its message is gone. */
        val refusal: Refusal? = null,
    ) : QueryLogState
}
