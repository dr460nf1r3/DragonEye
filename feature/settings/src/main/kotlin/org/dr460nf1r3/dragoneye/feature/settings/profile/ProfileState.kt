package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.model.Profile

@Immutable
sealed interface ProfileState {
    /** Also while the app signs out and deletes the profile. */
    data object Loading : ProfileState

    data object Deleted : ProfileState

    data class Content(
        val profile: Profile,
        val isActive: Boolean,
        val session: SessionState,
        val sources: SourcesState,
        val problem: ProfileProblem? = null,
    ) : ProfileState
}

/** What the phone could not write. */
enum class ProfileProblem {
    NOT_SAVED,

    /** At least a part of the data is still there. */
    NOT_DELETED,
}
