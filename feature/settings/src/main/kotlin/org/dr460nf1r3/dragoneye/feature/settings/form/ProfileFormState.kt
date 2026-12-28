package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.RelayAccount
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.settings.relay.RelayProblem

@Immutable
sealed interface ProfileFormState {
    /** Also while the app saves the profile. */
    data object Loading : ProfileFormState

    /**
     * The [problems] are empty until the user tries to save. The token of the relay is never in the state, only the
     * information that the app has one for the relay of the [form]. After a [relayProblem] the profile is stored.
     */
    data class Editing(
        val form: ProfileForm,
        val isNew: Boolean,
        val problems: Map<FormField, FormProblem> = emptyMap(),
        val isRelayTokenSaved: Boolean = false,
        /** To whom the saved token belongs. Null until the relay answers. */
        val relayAccount: RelayAccount? = null,
        val relayProblem: RelayProblem? = null,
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

/** The app saved the pasted token of the relay or cannot use it. A failure of the phone or of the network keeps it. */
internal val ProfileFormState.hasUsedToken: Boolean
    get() =
        when (this) {
            is ProfileFormState.Saved -> {
                true
            }

            is ProfileFormState.Editing -> {
                relayProblem != null && (isRelayTokenSaved || relayProblem !is RelayProblem.Failed)
            }

            ProfileFormState.Loading, is ProfileFormState.AskLocalNetwork -> {
                false
            }
        }
