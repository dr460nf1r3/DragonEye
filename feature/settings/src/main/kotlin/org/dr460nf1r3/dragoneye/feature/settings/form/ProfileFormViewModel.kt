package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.savedstate.SavedState
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import java.util.UUID

private const val DRAFT = "draft"

/** The [id] is null for a new profile. */
@HiltViewModel(assistedFactory = ProfileFormViewModel.Factory::class)
class ProfileFormViewModel
    @AssistedInject
    constructor(
        @Assisted private val id: String?,
        private val profiles: ProfileStore,
        private val sessions: Sessions,
        private val savedState: SavedStateHandle,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow<ProfileFormState>(ProfileFormState.Loading)
        private var earlier: Profile? = null

        val state: StateFlow<ProfileFormState> = mutableState.asStateFlow()

        init {
            viewModelScope.launch {
                earlier = profiles.profiles.first().find { it.id.value == id }
                val form = draft() ?: earlier?.toForm() ?: ProfileForm()
                mutableState.value = ProfileFormState.Editing(form, isNew = earlier == null)
            }
        }

        fun change(form: ProfileForm) {
            val editing = state.value as? ProfileFormState.Editing ?: return
            savedState[DRAFT] = encodeToSavedState(form)
            val problems = if (editing.problems.isEmpty()) emptyMap() else form.problems()
            mutableState.value = editing.copy(form = form, problems = problems)
        }

        fun save() {
            val editing = state.value as? ProfileFormState.Editing ?: return
            val problems = editing.form.problems()
            if (problems.isEmpty()) {
                mutableState.value = ProfileFormState.Loading
                viewModelScope.launch { mutableState.value = ProfileFormState.Saved(store(editing), editing.isNew) }
            } else {
                mutableState.value = editing.copy(problems = problems)
            }
        }

        // Android can end the app while the user copies an address from another one.
        private fun draft(): ProfileForm? = savedState.get<SavedState>(DRAFT)?.let { decodeFromSavedState(it) }

        private suspend fun store(editing: ProfileFormState.Editing): Profile {
            val old = earlier
            val profile = editing.form.toProfile(old?.id ?: ProfileId(UUID.randomUUID().toString()), old)
            if (old != null && !old.keepsSession(profile)) sessions.signOut(old.id)
            profiles.save(profile)
            return profile
        }

        @AssistedFactory
        fun interface Factory {
            fun create(id: String?): ProfileFormViewModel
        }
    }

// A session only belongs to the login that created it. A password or a token must also never go to another Grafana than
// the one that the user typed it for.
internal fun Profile.keepsSession(changed: Profile): Boolean =
    login == changed.login && (login is LoginMethod.Oidc || grafanaUrl == changed.grafanaUrl)
