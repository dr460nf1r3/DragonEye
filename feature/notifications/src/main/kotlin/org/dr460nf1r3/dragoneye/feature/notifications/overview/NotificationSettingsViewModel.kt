package org.dr460nf1r3.dragoneye.feature.notifications.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import org.dr460nf1r3.dragoneye.core.notify.PushDistributor
import org.dr460nf1r3.dragoneye.feature.notifications.profile.ProfileSettings
import org.dr460nf1r3.dragoneye.feature.notifications.profile.ProfileSettingsReader
import org.dr460nf1r3.dragoneye.feature.notifications.profile.PushServices
import javax.inject.Inject

private const val KEEP_FOR_ROTATION_MILLIS = 5_000L

@HiltViewModel
internal class NotificationSettingsViewModel
    @Inject
    constructor(
        private val profiles: ProfileStore,
        private val changes: SettingsChanges,
        store: NotificationStore,
        reader: ProfileSettingsReader,
        appLock: AppLockSettings,
        private val push: PushServices,
    ) : ViewModel() {
        private val refreshes = MutableStateFlow(0)

        val state: StateFlow<NotificationSettingsState> =
            combine(
                flow = activeSettings(reader),
                flow2 = store.rules,
                flow3 = appLock.enabled,
                flow4 = changes.problem,
                transform = NotificationSettingsState::Content,
            ).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(KEEP_FOR_ROTATION_MILLIS),
                initialValue = NotificationSettingsState.Loading,
            )

        /**
         * The screen calls it each time that the user comes to it, because the user can install a distributor or
         * sign in somewhere else. Nothing loads before the first call.
         */
        fun refresh() {
            refreshes.update { it + 1 }
        }

        fun choose(choice: PushChoice) {
            viewModelScope.launch {
                if (changes.changeProfile { it.copy(choice = choice) }) push.register()
            }
        }

        fun chooseDistributor(distributor: PushDistributor) {
            viewModelScope.launch {
                push.choose(distributor)
                refresh()
            }
        }

        /** The polling follows the store, so it needs no registration. */
        fun choosePeriod(minutes: Int) {
            viewModelScope.launch { changes.changeProfile { it.copy(pollingMinutes = minutes) } }
        }

        /** The receivers are a filter on the phone, and the relay does not know them. */
        fun chooseAllReceivers() {
            viewModelScope.launch { changes.changeProfile { it.copy(receivers = emptySet()) } }
        }

        fun toggleReceiver(name: String) {
            viewModelScope.launch {
                changes.changeProfile { state ->
                    val chosen = state.receivers
                    state.copy(receivers = if (name in chosen) chosen - name else chosen + name)
                }
            }
        }

        fun registerAgain() {
            push.register()
        }

        fun changeRules(change: (NotificationRules) -> NotificationRules) {
            viewModelScope.launch { changes.changeRules(change) }
        }

        /** The user saw it. */
        fun forgetProblem() {
            changes.forgetProblem()
        }

        private fun activeSettings(reader: ProfileSettingsReader): Flow<ProfileSettings?> =
            profiles.active.distinctUntilChanged().flatMapLatest { profile ->
                if (profile == null) flowOf(null) else reader.settings(profile, refreshes.filter { it > 0 })
            }
    }
