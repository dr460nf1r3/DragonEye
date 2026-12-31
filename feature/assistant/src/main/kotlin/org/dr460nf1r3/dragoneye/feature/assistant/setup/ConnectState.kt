package org.dr460nf1r3.dragoneye.feature.assistant.setup

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelList
import org.dr460nf1r3.dragoneye.feature.assistant.ModelName

@Immutable
internal sealed interface ConnectState {
    data object Loading : ConnectState

    /** A connection that was already in use has its new values. */
    data object Saved : ConnectState

    data class Editing(
        val profile: String = "",
        val form: ConnectionForm = ConnectionForm(),
        val isNew: Boolean = true,
        /** The connections of other profiles, for a profile that has none. */
        val offered: List<ModelName> = emptyList(),
        /** The app uses the stored key if the user types no other one. */
        val hasStoredKey: Boolean = false,
        val addressProblem: AddressProblem? = null,
        val isModelMissing: Boolean = false,
        val models: Models? = null,
        val step: ConnectStep? = null,
        val failure: ConnectFailure? = null,
    ) : ConnectState {
        val hasProblem: Boolean get() = addressProblem != null || isModelMissing
    }

    /** The open list of the models. The [list] is null while it loads. */
    data class Models(
        val list: ModelList? = null,
    )
}
