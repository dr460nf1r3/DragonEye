package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.Profile

@Immutable
sealed interface ProfileFormState {
    /** Also while the app saves the profile. */
    data object Loading : ProfileFormState

    /** The [problems] are empty until the user tries to save. */
    data class Editing(
        val form: ProfileForm,
        val isNew: Boolean,
        val problems: Map<FormField, FormProblem> = emptyMap(),
    ) : ProfileFormState

    data class Saved(
        val profile: Profile,
        val isNew: Boolean,
    ) : ProfileFormState
}
