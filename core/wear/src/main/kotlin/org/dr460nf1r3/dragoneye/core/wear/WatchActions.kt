package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.toProblem
import org.dr460nf1r3.dragoneye.core.notify.ActionResult
import org.dr460nf1r3.dragoneye.core.notify.NotificationActions
import org.dr460nf1r3.dragoneye.core.notify.isRefreshNeeded
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaDuration

// The time of the undo starts on the watch, so the answer and the undo still have to travel.
private val KEPT_FOR = (UNDO_FOR + 5.seconds).toJavaDuration()

// The watch waits 20 seconds for an answer. The rest is for two clocks that are not equal.
private val VALID_FOR = Duration.ofMinutes(1)

// The data proxy of Grafana gives up after 30 seconds by default. Until then, a write that the phone stopped can still
// get to Alertmanager.
private val SERVER_LIMIT = Duration.ofSeconds(30)
private val LATEST_WRITE = REQUEST_LIMIT.toJavaDuration() + SERVER_LIMIT

private const val MAX_ID_LENGTH = 64

/** The server does an action or an undo in this time or never, also if its clock differs from the one of the watch. */
public val ENDS_WITHIN: Duration = VALID_FOR + KEPT_FOR + LATEST_WRITE

/** Writes to Alertmanager at once and never two times. An undo ends the silence of an action. */
@Singleton
public class WatchActions
    @Inject
    constructor(
        private val profiles: ProfileStore,
        private val permission: WatchPermission,
        private val actions: NotificationActions,
        private val log: ActionLog,
        private val clock: Clock,
    ) {
        // An undo can arrive while its action still writes, and must not miss the silence.
        private val mutex = Mutex()

        // By the ID of the action, for its undo.
        private val attempts = mutableMapOf<String, Attempt>()

        internal suspend fun act(request: WatchRequest.Act): ActionEnd =
            mutex.withLock {
                forgetOldAttempts()
                val profile = find(request.profile)
                val refusal = refusalOf(request, profile) ?: refusalOfCopy(request)
                if (profile == null || refusal != null) {
                    ActionEnd(WatchAnswer.Refused(refusal ?: Refusal.NO_PROFILE))
                } else {
                    val change = ActionEnd.Change(profile, request.alert, isUndo = false)
                    val now = clock.instant()
                    val attempt =
                        Attempt(request = request, silence = null, endedAt = now, shownFrom = now + LATEST_WRITE)
                    attempts[request.id] = attempt
                    val result = limited { actions.run(profile, request.action, setOf(request.alert)) }
                    val silence = (result as? ActionResult.Done)?.silence
                    attempts[request.id] =
                        attempt.copy(silence = silence, endedAt = clock.instant(), shownFrom = endOf(result))
                    result.toEnd(change)
                }
            }

        internal suspend fun undo(request: WatchRequest.Undo): ActionEnd =
            mutex.withLock {
                forgetOldAttempts()
                val attempt = attempts[request.id]
                val refusal = permission.refusalFor(request.lock)
                val profile = attempt?.let { find(it.request.profile) }
                when {
                    refusal != null -> {
                        ActionEnd(WatchAnswer.Refused(refusal))
                    }

                    attempt?.silence == null -> {
                        ActionEnd(WatchAnswer.TooLate)
                    }

                    profile == null -> {
                        ActionEnd(WatchAnswer.Refused(Refusal.NO_PROFILE))
                    }

                    else -> {
                        val used = attempt.copy(silence = null, shownFrom = clock.instant() + LATEST_WRITE)
                        attempts[request.id] = used
                        val result = limited { actions.undo(profile, attempt.silence) }
                        attempts[request.id] = used.copy(shownFrom = endOf(result))
                        result.toEnd(ActionEnd.Change(profile, attempt.request.alert, isUndo = true))
                    }
                }
            }

        /**
         * Waits for the action with this [id] and its undo. After that, neither of them can start. Data from the
         * returned time on has their end. Null if nobody can promise it.
         */
        internal suspend fun close(id: String): Instant? =
            mutex.withLock {
                val attempt = attempts[id]
                if (attempt != null) attempts[id] = attempt.copy(silence = null)
                val now = clock.instant()
                val isNew = if (id.length > MAX_ID_LENGTH) null else isNew(id, until = now + VALID_FOR + VALID_FOR)
                when (isNew) {
                    null -> null
                    true -> attempt?.shownFrom ?: now
                    false -> attempt?.shownFrom ?: now + SERVER_LIMIT
                }
            }

        // Null if the server can still do it.
        private fun endOf(result: ActionResult?): Instant =
            clock.instant() + if (result == null) SERVER_LIMIT else Duration.ZERO

        // The same bytes can arrive a second time, and after an undo they would make a new silence. A new process only
        // knows from the log that a write can still be on its way.
        private suspend fun refusalOfCopy(request: WatchRequest.Act): Refusal? =
            when (isNew(request.id, until = checkNotNull(request.sentAt) + VALID_FOR + LATEST_WRITE)) {
                null -> Refusal.NOT_SAVED
                false -> Refusal.INVALID
                true -> null
            }

        // Null if the file does not work.
        private suspend fun isNew(
            id: String,
            until: Instant,
        ): Boolean? =
            try {
                log.add(id = id, until = until, now = clock.instant())
            } catch (_: IOException) {
                null
            }

        private fun Instant.isNear(): Boolean = Duration.between(this, clock.instant()).abs() <= VALID_FOR

        private suspend fun refusalOf(
            request: WatchRequest.Act,
            profile: Profile?,
        ): Refusal? =
            when {
                !request.alert.isValid || request.id.length > MAX_ID_LENGTH -> Refusal.INVALID
                request.sentAt == null -> Refusal.INVALID
                !request.sentAt.isNear() -> Refusal.WRONG_TIME
                profile == null -> Refusal.NO_PROFILE
                else -> permission.refusalFor(request.lock)
            }

        private suspend fun find(id: ProfileId): Profile? = profiles.profiles.first().find { it.id == id }

        private fun forgetOldAttempts() {
            val oldest = clock.instant() - KEPT_FOR
            attempts.values.removeAll { it.endedAt < oldest }
        }

        // Null if nobody knows the end, as with a lost answer.
        private suspend fun limited(write: suspend () -> ActionResult): ActionResult? =
            withTimeoutOrNull(REQUEST_LIMIT) { write() }.takeUnless { it == ActionResult.Failed(StackError.AnswerLost) }

        private data class Attempt(
            val request: WatchRequest.Act,
            /** Null if there is nothing to take back. */
            val silence: SilenceId?,
            val endedAt: Instant,
            /** Data from this time on has the end of the last write. */
            val shownFrom: Instant,
        )
    }

private fun ActionResult?.toEnd(change: ActionEnd.Change) =
    ActionEnd(answer = toAnswer(), change = change.takeIf { this?.isRefreshNeeded != false })

private fun ActionResult?.toAnswer(): WatchAnswer =
    when (this) {
        null -> {
            WatchAnswer.Unknown
        }

        is ActionResult.Done -> {
            WatchAnswer.Silenced
        }

        ActionResult.TakenBack -> {
            WatchAnswer.TakenBack
        }

        is ActionResult.NothingToDo -> {
            WatchAnswer.NothingToDo(states.toNoNeed())
        }

        is ActionResult.SilenceChanged, ActionResult.SilenceOver -> {
            WatchAnswer.NothingToDo(NoNeed.OVER)
        }

        ActionResult.OpenApp -> {
            WatchAnswer.ConfirmOnPhone
        }

        is ActionResult.Failed -> {
            if (error is StackError.Forbidden) {
                WatchAnswer.Refused(Refusal.NOT_PERMITTED)
            } else {
                WatchAnswer.Failed(error.toProblem())
            }
        }
    }

private fun Set<AlertState>.toNoNeed() =
    when {
        isEmpty() -> NoNeed.OVER
        AlertState.SILENCED in this -> NoNeed.SILENCED
        else -> NoNeed.SUPPRESSED
    }
