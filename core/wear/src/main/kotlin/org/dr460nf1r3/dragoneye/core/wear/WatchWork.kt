package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.toProblem
import org.dr460nf1r3.dragoneye.core.notify.ActionResult
import org.dr460nf1r3.dragoneye.core.notify.NotificationActions
import org.dr460nf1r3.dragoneye.core.notify.RefreshQueue
import org.dr460nf1r3.dragoneye.core.notify.isRefreshNeeded
import org.dr460nf1r3.dragoneye.core.notify.refreshAfterAction
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

// Google Play services wait for one minute, and an action has this limit two times after the time for the undo.
private val LIMIT = 8.seconds

/** Does on the phone what the watch asked for. The [source] must tell the [publisher] each answer. */
public class WatchWork
    @Inject
    constructor(
        private val source: AlertSource,
        private val publisher: WatchPublisher,
        private val actions: NotificationActions,
        private val queue: RefreshQueue,
    ) {
        internal suspend fun refresh(profile: Profile): WatchAnswer {
            publisher.expect(profile.id)
            return when (val answer = withTimeoutOrNull(LIMIT) { source.alerts(profile) }) {
                null -> WatchAnswer.Failed(ReadProblem.UNREACHABLE)
                is Outcome.Failure -> WatchAnswer.Failed(answer.error.toProblem())
                is Outcome.Success -> WatchAnswer.Refreshed
            }
        }

        // The queue does nothing for a profile without notifications, so the watch gets a refresh of its own.
        internal suspend fun act(
            profile: Profile,
            request: WatchRequest.Act,
        ): WatchAnswer {
            val alerts = setOf(request.alert)
            val result = withTimeoutOrNull(LIMIT) { actions.run(profile, request.action, alerts) }
            if (result == null || result.isRefreshNeeded) {
                queue.refreshAfterAction(profile.id, alerts, isUndo = false)
                refresh(profile)
            }
            return result?.toAnswer() ?: WatchAnswer.Unknown
        }

        private fun ActionResult.toAnswer(): WatchAnswer =
            when (this) {
                is ActionResult.Done -> {
                    WatchAnswer.Silenced
                }

                ActionResult.TakenBack -> {
                    WatchAnswer.TakenBack
                }

                is ActionResult.SilenceChanged, ActionResult.SilenceOver, ActionResult.NothingToDo -> {
                    WatchAnswer.NothingToDo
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
    }
