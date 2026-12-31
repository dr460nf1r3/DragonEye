package org.dr460nf1r3.dragoneye.feature.assistant.setup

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
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.current
import org.dr460nf1r3.dragoneye.core.ui.input.clearSecret
import org.dr460nf1r3.dragoneye.feature.assistant.serverName

private const val DRAFT = "draft"

/** The [id] is null for a profile without an assistant, which then gets a new connection or a stored one. */
@HiltViewModel(assistedFactory = ConnectViewModel.Factory::class)
internal class ConnectViewModel
    @AssistedInject
    constructor(
        @Assisted private val id: String?,
        settings: AssistantSettings,
        private val own: OwnProfile,
        private val server: ModelServer,
        private val savedState: SavedStateHandle,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow<ConnectState>(ConnectState.Loading)
        private val stored = StoredConnections(id, settings)
        private var checked: ModelConnection? = null
        private var work: Job? = null

        val state: StateFlow<ConnectState> = mutableState.asStateFlow()

        /** It survives a rotation. It is never in the saved state, because Android writes that to the storage. */
        val key = TextFieldState()

        init {
            viewModelScope.launch { stored.follow { mutableState.edit(stored::describe) } }
            viewModelScope.launch { own.current()?.let { open(it) } }
        }

        fun change(form: ConnectionForm) {
            val editing = state.value as? ConnectState.Editing ?: return
            work?.cancel()
            savedState[DRAFT] = encodeToSavedState(form)
            val changed = editing.copy(form = form, models = null, step = null, failure = null)
            mutableState.value = stored.describe(if (editing.hasProblem) changed.withProblems() else changed)
        }

        /** Asks the server for its models. The user can still type a name if it has no list. */
        fun openModels() {
            val editing = state.value as? ConnectState.Editing ?: return
            val problem = editing.form.problemOfAddress()
            if (problem != null) {
                mutableState.value = editing.copy(addressProblem = problem)
            } else {
                start(editing.form) { connection ->
                    mutableState.edit { it.copy(models = ConnectState.Models()) }
                    val list = server.models(connection)
                    mutableState.edit { it.copy(models = ConnectState.Models(list)) }
                }
            }
        }

        fun check() {
            val editing = (state.value as? ConnectState.Editing)?.withProblems() ?: return
            mutableState.value = editing.copy(failure = null)
            if (editing.hasProblem) return
            start(editing.form) { connection ->
                mutableState.edit { it.copy(step = ConnectStep.Checking) }
                when (val check = server.check(connection)) {
                    is ServerCheck.Failed -> mutableState.edit { it.copy(step = null, failure = check.failure) }
                    is ServerCheck.Works -> check.connection.let { if (stored.isAgreed(it)) store(it) else warn(it) }
                }
            }
        }

        /** The request goes on with and without the permission. */
        fun continueAfterQuestion() {
            mutableState.edit { it.copy(step = null) }
        }

        /** The connection already works for another profile, so only the agreement is missing. */
        fun offer(id: ConnectionId) {
            stored.find { it == id }?.let(::warn)
        }

        fun confirm() {
            val connection = checked ?: return
            checked = null
            work = viewModelScope.launch { store(connection) }
        }

        /** Closes the warning or the list of the models. */
        fun dismiss() {
            work?.cancel()
            checked = null
            mutableState.edit { it.copy(step = null, models = null) }
        }

        private suspend fun open(profile: Profile) {
            stored.load()
            val edited = stored.edited
            mutableState.value =
                if (id != null && edited == null) {
                    ConnectState.Saved
                } else {
                    val form = savedState.draft() ?: edited?.toForm() ?: ConnectionForm()
                    stored.describe(ConnectState.Editing(profile.name, form, isNew = edited == null))
                }
        }

        private fun start(
            form: ConnectionForm,
            request: suspend (ModelConnection) -> Unit,
        ) {
            val connection = stored.connectionOf(form, key.text.toString())
            work?.cancel()
            work =
                viewModelScope.launch {
                    val blocked = server.newBlockedHost(connection)
                    if (blocked != null) mutableState.ask(ConnectStep.AskLocalNetwork(blocked))
                    request(connection)
                }
        }

        private fun warn(connection: ModelConnection) {
            checked = connection
            val warning = ConnectStep.Warning(serverName(connection.address))
            mutableState.edit { it.copy(step = warning, failure = null) }
        }

        // The page of a new connection stays below the one of the assistant, and is empty when the user turns it off.
        private suspend fun store(connection: ModelConnection) {
            val profile = own.current() ?: return
            val written = stored.write(connection, profile.id)
            if (written is Outcome.Failure) {
                mutableState.edit { it.copy(step = null, failure = ConnectFailure.OfPhone(written.error)) }
                return
            }
            key.clearSecret()
            savedState.remove<SavedState>(DRAFT)
            if (id == null) {
                mutableState.value = ConnectState.Loading
                stored.awaitOff(profile.id)
                open(profile)
            } else {
                mutableState.value = ConnectState.Saved
            }
        }

        @AssistedFactory
        fun interface Factory {
            fun create(id: String?): ConnectViewModel
        }
    }

internal fun MutableStateFlow<ConnectState>.edit(change: (ConnectState.Editing) -> ConnectState.Editing) {
    update { if (it is ConnectState.Editing) change(it) else it }
}

internal suspend fun MutableStateFlow<ConnectState>.ask(question: ConnectStep.AskLocalNetwork) {
    edit { it.copy(step = question) }
    first { (it as? ConnectState.Editing)?.step != question }
}

internal fun ConnectState.Editing.withProblems(): ConnectState.Editing =
    copy(addressProblem = form.problemOfAddress(), isModelMissing = form.model.isBlank())

internal fun SavedStateHandle.draft(): ConnectionForm? = get<SavedState>(DRAFT)?.let { decodeFromSavedState(it) }
