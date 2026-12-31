package org.dr460nf1r3.dragoneye.wear.app.action

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction
import org.dr460nf1r3.dragoneye.core.wear.ENDS_WITHIN
import org.dr460nf1r3.dragoneye.core.wear.PhoneLink
import org.dr460nf1r3.dragoneye.core.wear.PhoneReply
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.core.wear.UNDO_FOR
import org.dr460nf1r3.dragoneye.core.wear.WatchAnswer
import org.dr460nf1r3.dragoneye.core.wear.WatchRequest
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toKotlinDuration

// As long as the confirmations of Wear OS.
private val CLOSE_AFTER = 4.seconds

// The clocks of the watch and the phone are not equal.
private val SPARE_TIME = 1.seconds

@HiltViewModel
internal class ActionViewModel
    @Inject
    constructor(
        private val phone: PhoneLink,
        private val lock: ScreenLock,
        private val clock: Clock,
    ) : ViewModel() {
        private val now = MutableStateFlow<ActionState?>(null)

        /** Null while there is nothing to show. */
        val state: StateFlow<ActionState?> = now.asStateFlow()

        private val doubts = MutableStateFlow(emptyMap<PhoneTarget, Instant>())

        /** The alerts whose last action can be saved or not, each with the first time of data that shows it. */
        val unsure: StateFlow<Map<PhoneTarget, Instant>> = doubts.asStateFlow()

        private var screen: Job? = null
        private var last: WatchRequest.Act? = null

        fun act(
            target: PhoneTarget,
            action: NotificationAction,
        ) {
            val alert = target.alert
            if (now.value.isWorking || alert == null) return
            val request =
                WatchRequest.Act(
                    id = UUID.randomUUID().toString(),
                    profile = target.profile,
                    alert = alert,
                    action = action,
                    lock = lock.state(),
                    sentAt = clock.instant(),
                )
            last = request
            show(ActionState.Sending) {
                val end = ask(target, request, id = request.id)
                if (end == null) offerUndo(action) else showEnd(end, target)
            }
        }

        fun undo() {
            val act = last
            if (now.value !is ActionState.Done || act == null) return
            val target = PhoneTarget(act.profile, act.alert)
            show(ActionState.TakingBack) {
                val end = ask(target, WatchRequest.Undo(act.id, lock.state()), id = act.id)
                showEnd(end ?: PhoneEnd.TAKEN_BACK, target)
            }
        }

        fun open(target: PhoneTarget) {
            if (now.value.isWorking) return
            show(ActionState.Opening) {
                showEnd(if (phone.open(target)) PhoneEnd.OPENED else PhoneEnd.NOT_OPENED, target)
            }
        }

        /** The phone goes on with a request that it has. */
        fun close() {
            screen?.cancel()
            now.value = null
        }

        private fun show(
            first: ActionState,
            next: suspend () -> Unit,
        ) {
            screen?.cancel()
            now.value = first
            screen = viewModelScope.launch { next() }
        }

        // The end also counts when the user left the screen before it.
        private suspend fun ask(
            target: PhoneTarget,
            request: WatchRequest,
            id: String,
        ): PhoneEnd? {
            val sentAt = clock.instant()
            val answer =
                viewModelScope.async {
                    val end = phone.send(request).toEnd()
                    if (end?.isUnsure == true) doubt(target, id, sentAt + ENDS_WITHIN)
                    end
                }
            return answer.await()
        }

        // The phone reads the alerts before it writes, so newer data alone does not show the end. A refresh changes
        // nothing on the server, so it can follow a lost answer, and the phone then says which data has the end.
        private fun doubt(
            target: PhoneTarget,
            id: String,
            latestEnd: Instant,
        ) {
            doubts.update { it + (target to latestEnd) }
            viewModelScope.launch {
                val reply = phone.send(WatchRequest.Refresh(target.profile, after = id))
                val refreshed = (reply as? PhoneReply.Answered)?.answer as? WatchAnswer.Refreshed
                refreshed?.validFrom?.let { validFrom ->
                    doubts.update { it + (target to validFrom) }
                    refreshAt(validFrom, target)
                }
            }
        }

        // The server can still do what the phone gave up, and nobody else asks for the data from after that.
        private suspend fun refreshAt(
            validFrom: Instant,
            target: PhoneTarget,
        ) {
            val left = Duration.between(clock.instant(), validFrom)
            if (left > Duration.ZERO) {
                delay(left.toKotlinDuration() + SPARE_TIME)
                phone.send(WatchRequest.Refresh(target.profile))
            }
        }

        private suspend fun offerUndo(action: NotificationAction) {
            for (left in UNDO_FOR.inWholeSeconds downTo 1) {
                now.value = ActionState.Done(action, secondsLeft = left.toInt())
                delay(1.seconds)
            }
            now.value = null
        }

        private suspend fun showEnd(
            end: PhoneEnd,
            target: PhoneTarget,
        ) {
            now.value = ActionState.Ended(end, target.takeIf { end.isForPhone })
            if (end.isWanted) {
                delay(CLOSE_AFTER)
                now.value = null
            }
        }
    }

internal val ActionState?.isWorking: Boolean
    get() = this == ActionState.Sending || this == ActionState.TakingBack || this == ActionState.Opening
