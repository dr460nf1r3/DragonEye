package org.dr460nf1r3.dragoneye.wear.app.alerts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.PhoneLink
import org.dr460nf1r3.dragoneye.core.wear.WatchRequest
import org.dr460nf1r3.dragoneye.core.wear.shown
import org.dr460nf1r3.dragoneye.wear.app.action.PhoneEnd
import org.dr460nf1r3.dragoneye.wear.app.action.toEnd
import java.time.Clock
import java.time.Duration
import javax.inject.Inject
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val NEW_FOR = Duration.ofMinutes(1)

// A turn of the wrist closes and opens the screen, and the flow of the Data Layer starts with a read.
private val KEEP_FOR = 5.seconds

@HiltViewModel
internal class AlertsViewModel
    @Inject
    constructor(
        private val phone: PhoneLink,
        private val clock: Clock,
    ) : ViewModel() {
        // Only in memory, so the watch follows the phone when it starts again.
        private val choice = MutableStateFlow<ProfileId?>(null)
        private val refresh = MutableStateFlow<Refresh?>(null)

        // How often the user began to look at the watch.
        private val looks = MutableStateFlow(0)

        // The age of the data changes without an event. The delay stands still while the watch sleeps.
        @OptIn(ExperimentalCoroutinesApi::class)
        private val minutes =
            looks.transformLatest { look ->
                while (true) {
                    emit(look)
                    delay(1.minutes)
                }
            }

        val state: StateFlow<AlertsState> =
            combine(flow = phone.data, flow2 = choice, flow3 = refresh, flow4 = minutes) { data, choice, refresh, _ ->
                when (data) {
                    PhoneData.Missing -> AlertsState.Missing(refresh is Refresh.Running, refresh.problemWith(data))
                    PhoneData.UpdateWatch -> AlertsState.UpdateWatch
                    PhoneData.UpdatePhone -> AlertsState.UpdatePhone
                    is PhoneData.Alerts -> data.toState(choice, refresh)
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(KEEP_FOR.inWholeMilliseconds), AlertsState.Loading)

        fun choose(profile: ProfileId) {
            choice.value = profile
        }

        /** The [state] with the age that its data has at this moment. */
        fun stateNow(): AlertsState {
            val state = state.value
            return if (state is AlertsState.Shown) state.copy(now = clock.instant()) else state
        }

        /** Asks the phone if the user looks at something that is not from this minute. */
        fun refreshOld() {
            looks.update { it + 1 }
            val state = state.value
            val isNew = state is AlertsState.Shown && state.alerts.reading.isFromThisMinute()
            if (!isNew) refresh()
        }

        fun refresh() {
            when (val state = state.value) {
                is AlertsState.Missing -> ask(profile = null)
                is AlertsState.Shown -> ask(state.alerts.profile)
                AlertsState.Loading, AlertsState.UpdatePhone, AlertsState.UpdateWatch -> Unit
            }
        }

        private fun ask(profile: ProfileId?) {
            if (refresh.value is Refresh.Running) return
            refresh.value = Refresh.Running
            viewModelScope.launch {
                val end = phone.send(WatchRequest.Refresh(profile)).toEnd()?.takeUnless { it.isNothingToRead(profile) }
                refresh.value = end?.toFailure(phone.data.first())
            }
        }

        private fun Reading<*>.isFromThisMinute(): Boolean {
            val readAt = last?.readAt
            return problem == null && readAt != null && Duration.between(readAt, clock.instant()) <= NEW_FOR
        }

        private fun PhoneData.Alerts.toState(
            choice: ProfileId?,
            refresh: Refresh?,
        ) = AlertsState.Shown(
            alerts = shown(choice),
            profiles = profiles,
            now = clock.instant(),
            isRefreshing = refresh is Refresh.Running,
            problem = refresh.problemWith(this),
        )
    }

internal fun Refresh?.problemWith(data: PhoneData): PhoneEnd? =
    (this as? Refresh.Failed)?.takeIf { it.data == data }?.end

// Without a profile in the request, the phone has none at all, which is no failure.
internal fun PhoneEnd.isNothingToRead(profile: ProfileId?) = profile == null && this == PhoneEnd.PROFILE_GONE

internal fun PhoneEnd.toFailure(data: PhoneData) =
    Refresh.Failed(end = if (isUnsure) PhoneEnd.NOT_REFRESHED else this, data = data)
