package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.compose.foundation.text.input.TextFieldState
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
import org.dr460nf1r3.dragoneye.core.alerts.RelayAccount
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.feature.settings.login.clearSecret
import org.dr460nf1r3.dragoneye.feature.settings.relay.RelayProblem
import org.dr460nf1r3.dragoneye.feature.settings.relay.RelaySetup
import org.dr460nf1r3.dragoneye.feature.settings.relay.RelayState
import org.dr460nf1r3.dragoneye.feature.settings.relay.TokenField
import org.dr460nf1r3.dragoneye.feature.settings.relay.tokenField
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
        private var kept: RelayState.Kept? = null
        private var isRelayRetry = false

        val state: StateFlow<ProfileFormState> = mutableState.asStateFlow()

        /** The relay shows a token only once, so it must survive a rotation. It is never in the saved state. */
        internal val relayToken = TextFieldState()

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
                        relay = relayOf(form),
                    )
                known?.let { showAccount(it) }
            }
        }

        // The form does not wait for the relay. A save in the meantime can belong to another token.
        private suspend fun showAccount(profile: Profile) {
            val asked = kept ?: return
            val answer = RelayState.Kept(relay.accountOf(profile))
            if (kept !== asked) return
            kept = answer
            mutableState.update { state ->
                if (state is ProfileFormState.Editing && state.relay is RelayState.Kept) {
                    state.copy(relay = answer)
                } else {
                    state
                }
            }
        }

        fun change(form: ProfileForm) {
            val editing = state.value as? ProfileFormState.Editing ?: return
            savedState[DRAFT] = encodeToSavedState(form)
            val isSameRelay = form.relayUrl == editing.form.relayUrl
            if (!isSameRelay) relayToken.clearSecret()
            val problems = if (editing.problems.isEmpty()) emptyMap() else form.problems()
            mutableState.value =
                editing.copy(
                    form = form,
                    problems = problems,
                    relay = editing.relay.takeIf { isSameRelay && it is RelayProblem.NotSaved } ?: relayOf(form),
                    storageProblem = null,
                )
        }

        fun save() {
            val editing = state.value as? ProfileFormState.Editing ?: return
            val problems = editing.form.problems()
            val field = editing.relay.tokenField(relayToken)
            if (problems.isEmpty() && field != TokenField.ENTER_AGAIN) {
                val pasted = relayToken.text.toString().takeIf { field == TokenField.PASTED }
                mutableState.value = ProfileFormState.Loading
                viewModelScope.launch { mutableState.value = store(editing, pasted) }
            } else {
                mutableState.value = editing.copy(problems = problems)
            }
        }

        /**
         * Leaves the form although the relay does not work. The profile is stored since the last [save]. This is also
         * how the user chooses an older token, and a change since the save must then not get lost.
         */
        fun skipRelay() {
            val editing = state.value as? ProfileFormState.Editing ?: return
            val stored = earlier.takeIf { editing.relay is RelayProblem } ?: return
            if (editing.form.toProfile(stored.id, stored) == stored) {
                mutableState.value = ProfileFormState.Saved(stored, editing.isNew)
            } else {
                relayToken.clearSecret()
                isRelayRetry = false
                mutableState.value = editing.copy(relay = relayOf(editing.form))
                save()
            }
        }

        /** The app stores the profile with and without the permission, because a VPN can also reach the server. */
        fun continueSave() {
            mutableState.update { if (it is ProfileFormState.AskLocalNetwork) ProfileFormState.Loading else it }
        }

        // The token belongs to the stored profile, so the profile comes first.
        private suspend fun store(
            editing: ProfileFormState.Editing,
            pasted: String?,
        ): ProfileFormState {
            val old = earlier
            val typed = editing.form.toProfile(old?.id ?: ProfileId(UUID.randomUUID().toString()), old)
            if (!checks.permitsLimit(profile = typed, earlier = old)) {
                return editing.copy(problems = mapOf(FormField.CONFIRMATION_LIMIT to FormProblem.LOCKED))
            }
            checks
                .blockedHost(profile = typed, earlier = old)
                ?.let { host -> waitForAnswer(ProfileFormState.AskLocalNetwork(host)) }
            return withContext(NonCancellable) { store(typed = typed, editing = editing, pasted = pasted) }
        }

        // The sign-out needs the old profile for its relay and its login provider. The app closes the form with this
        // session, and the new profile must be stored nevertheless.
        private suspend fun store(
            typed: Profile,
            editing: ProfileFormState.Editing,
            pasted: String?,
        ): ProfileFormState {
            val old = earlier
            val isKept = old == null || old.keepsSession(typed)
            val end = if (isKept) Outcome.Success(Unit) else sessions.signOut(old.id)
            return when (val written = end.then { profiles.write(editing.form, typed) }) {
                is Outcome.Failure -> {
                    old?.let { remember(it, kept?.account) }
                    editing.copy(
                        problems = emptyMap(),
                        relay = editing.relay.takeIf { it is RelayProblem.NotSaved } ?: relayOf(editing.form),
                        storageProblem = written.error,
                    )
                }

                is Outcome.Success -> {
                    connect(profile = written.value, editing = editing, pasted = pasted)
                }
            }
        }

        private suspend fun connect(
            profile: Profile,
            editing: ProfileFormState.Editing,
            pasted: String?,
        ): ProfileFormState {
            savedState[STORED_PROFILE] = profile.id.value
            val problem =
                relay.connect(profile = profile, earlier = earlier, pasted = pasted, isRetry = isRelayRetry)
            isRelayRetry = problem != null
            if (problem !is RelayProblem.NotSaved) relayToken.clearSecret()
            remember(profile)
            return if (problem == null) {
                ProfileFormState.Saved(profile, editing.isNew)
            } else {
                editing
                    .copy(
                        problems = emptyMap(),
                        relay = problem,
                        storageProblem = null,
                    )
            }
        }

        private suspend fun waitForAnswer(question: ProfileFormState.AskLocalNetwork) {
            mutableState.value = question
            mutableState.first { it != question }
        }

        private suspend fun remember(
            profile: Profile,
            account: RelayAccount? = null,
        ) {
            earlier = profile
            kept = if (relay.hasToken(profile)) RelayState.Kept(account) else null
        }

        // The end of a session also deletes the token of the relay.
        private fun relayOf(form: ProfileForm): RelayState {
            val old = earlier
            val changed = old?.let { form.toProfile(it.id, it) }
            val isKept = changed != null && changed.relayUrl == old.relayUrl && old.keepsSession(changed)
            return kept.takeIf { isKept } ?: RelayState.NoToken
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
