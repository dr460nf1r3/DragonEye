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
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.feature.settings.relay.RelaySetup
import java.util.UUID

private const val DRAFT = "draft"
private const val STORED_PROFILE = "stored profile"

/** The [id] is null for a new profile. */
@HiltViewModel(assistedFactory = ProfileFormViewModel.Factory::class)
class ProfileFormViewModel
    @AssistedInject
    constructor(
        @Assisted private val id: String?,
        private val profiles: ProfileStore,
        private val sessions: Sessions,
        private val relay: RelaySetup,
        private val checks: SaveChecks,
        private val savedState: SavedStateHandle,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow<ProfileFormState>(ProfileFormState.Loading)
        private var earlier: Profile? = null
        private var hasRelayToken = false
        private var isRelayRetry = false

        val state: StateFlow<ProfileFormState> = mutableState.asStateFlow()

        init {
            viewModelScope.launch {
                val stored = profiles.profiles.first()
                val opened = stored.find { it.id.value == id }
                val known = opened ?: stored.find { it.id.value == savedState.get<String>(STORED_PROFILE) }
                known?.let { remember(it) }
                val form = savedState.draft() ?: known?.toForm() ?: ProfileForm()
                mutableState.value =
                    ProfileFormState.Editing(
                        form = form,
                        isNew = opened == null,
                        isRelayTokenSaved = keepsRelayToken(form),
                    )
                if (known != null && hasRelayToken) showAccount(known)
            }
        }

        // The form does not wait for the relay. A save in the meantime can belong to another token.
        private suspend fun showAccount(profile: Profile) {
            val account = relay.accountOf(profile)
            mutableState.update { state ->
                if (state is ProfileFormState.Editing &&
                    earlier == profile
                ) {
                    state.copy(relayAccount = account)
                } else {
                    state
                }
            }
        }

        fun change(form: ProfileForm) {
            val editing = state.value as? ProfileFormState.Editing ?: return
            savedState[DRAFT] = encodeToSavedState(form)
            val problems = if (editing.problems.isEmpty()) emptyMap() else form.problems()
            mutableState.value =
                editing.copy(
                    form = form,
                    problems = problems,
                    isRelayTokenSaved = keepsRelayToken(form),
                    relayProblem = null,
                    storageProblem = null,
                )
        }

        /** The [relayToken] is what the user pasted, or empty to keep the saved one. It only lives in this call. */
        fun save(relayToken: String) {
            val editing = state.value as? ProfileFormState.Editing ?: return
            val problems = editing.form.problems()
            if (problems.isEmpty()) {
                mutableState.value = ProfileFormState.Loading
                viewModelScope.launch { mutableState.value = store(editing, relayToken) }
            } else {
                mutableState.value = editing.copy(problems = problems)
            }
        }

        /** Leaves the form although the relay does not work. The profile is stored since the last [save]. */
        fun skipRelay() {
            val editing = state.value as? ProfileFormState.Editing ?: return
            val stored = earlier.takeIf { editing.relayProblem != null } ?: return
            mutableState.value = ProfileFormState.Saved(stored, editing.isNew)
        }

        /** The app stores the profile with and without the permission, because a VPN can also reach the server. */
        fun continueSave() {
            mutableState.update { if (it is ProfileFormState.AskLocalNetwork) ProfileFormState.Loading else it }
        }

        // The token belongs to the stored profile, so the profile comes first.
        private suspend fun store(
            editing: ProfileFormState.Editing,
            relayToken: String,
        ): ProfileFormState {
            val old = earlier
            val typed = editing.form.toProfile(old?.id ?: ProfileId(UUID.randomUUID().toString()), old)
            if (!checks.permitsLimit(profile = typed, earlier = old)) {
                return editing.copy(problems = mapOf(FormField.CONFIRMATION_LIMIT to FormProblem.LOCKED))
            }
            checks
                .blockedHost(profile = typed, earlier = old)
                ?.let { host -> waitForAnswer(ProfileFormState.AskLocalNetwork(host)) }
            return withContext(NonCancellable) { store(typed = typed, editing = editing, relayToken = relayToken) }
        }

        // The app closes the form with the session of the old profile, and the new one must be stored nevertheless.
        private suspend fun store(
            typed: Profile,
            editing: ProfileFormState.Editing,
            relayToken: String,
        ): ProfileFormState {
            val old = earlier
            if (old != null && !old.keepsSession(typed)) sessions.signOut(old.id)
            return when (val written = profiles.write(editing.form, typed)) {
                is Outcome.Failure -> {
                    old?.let { remember(it) }
                    editing.copy(
                        problems = emptyMap(),
                        isRelayTokenSaved = keepsRelayToken(editing.form),
                        relayAccount = editing.relayAccount.takeIf { hasRelayToken },
                        storageProblem = written.error,
                    )
                }

                is Outcome.Success -> {
                    connect(profile = written.value, editing = editing, relayToken = relayToken)
                }
            }
        }

        private suspend fun connect(
            profile: Profile,
            editing: ProfileFormState.Editing,
            relayToken: String,
        ): ProfileFormState {
            savedState[STORED_PROFILE] = profile.id.value
            val problem =
                relay.connect(profile = profile, earlier = earlier, pasted = relayToken, isRetry = isRelayRetry)
            isRelayRetry = problem != null
            remember(profile)
            return if (problem == null) {
                ProfileFormState.Saved(profile, editing.isNew)
            } else {
                editing
                    .copy(
                        problems = emptyMap(),
                        isRelayTokenSaved = hasRelayToken,
                        relayAccount = null,
                        relayProblem = problem,
                        storageProblem = null,
                    )
            }
        }

        private suspend fun waitForAnswer(question: ProfileFormState.AskLocalNetwork) {
            mutableState.value = question
            mutableState.first { it != question }
        }

        private suspend fun remember(profile: Profile) {
            earlier = profile
            hasRelayToken = relay.hasToken(profile)
        }

        // The end of a session also deletes the token of the relay.
        private fun keepsRelayToken(form: ProfileForm): Boolean {
            val changed = earlier.takeIf { hasRelayToken }?.let { form.toProfile(it.id, it) }
            return changed != null && changed.relayUrl == earlier?.relayUrl && earlier?.keepsSession(changed) == true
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

// Android can end the app while the user copies an address from another one.
internal fun SavedStateHandle.draft(): ProfileForm? = get<SavedState>(DRAFT)?.let { decodeFromSavedState(it) }

// The data sources are not in the form, and they can change while it is open.
internal suspend fun ProfileStore.write(
    form: ProfileForm,
    typed: Profile,
): Outcome<Profile> =
    update(typed.id) { stored -> form.toProfile(stored.id, stored) }.then { stored ->
        if (stored == null) save(typed).then { Outcome.Success(typed) } else Outcome.Success(stored)
    }
