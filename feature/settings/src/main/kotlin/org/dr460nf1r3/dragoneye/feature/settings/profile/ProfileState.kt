package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError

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
        val problem: StackError? = null,
        /** Only the user can decide to delete the encrypted data then. */
        val isKeyMissing: Boolean = false,
    ) : ProfileState
}
