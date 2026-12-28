package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.settings.relay.RelayProblem
import org.dr460nf1r3.dragoneye.feature.settings.relay.RelayState

@Immutable
sealed interface ProfileFormState {
    /** Also while the app saves the profile. */
    data object Loading : ProfileFormState

    /** The [problems] are empty until the user tries to save. After a [RelayProblem] the profile is stored. */
    data class Editing(
        val form: ProfileForm,
        val isNew: Boolean,
        val problems: Map<FormField, FormProblem> = emptyMap(),
        val relay: RelayState = RelayState.NoToken,
        /** Nothing is stored. */
        val storageProblem: StackError? = null,
    ) : ProfileFormState

    /** Android blocks the [host] until the user grants the permission for the local network. */
    data class AskLocalNetwork(
        val host: String,
    ) : ProfileFormState

    data class Saved(
        val profile: Profile,
        val isNew: Boolean,
    ) : ProfileFormState
}
