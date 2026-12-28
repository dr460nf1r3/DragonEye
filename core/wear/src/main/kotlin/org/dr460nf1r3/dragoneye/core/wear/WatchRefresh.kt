package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.toProblem
import org.dr460nf1r3.dragoneye.core.notify.RefreshQueue
import org.dr460nf1r3.dragoneye.core.notify.refreshAfterAction
import javax.inject.Inject

// The watch has no newer data, whatever the phone knows.
private val NOT_WRITTEN = WatchAnswer.Failed(ReadProblem.FAILED)

/** Reads the alerts for the watch. The [source] must tell the [publisher] each answer. */
public class WatchRefresh
    @Inject
    constructor(
        private val source: AlertSource,
        private val publisher: WatchPublisher,
        private val queue: RefreshQueue,
    ) {
        internal suspend fun refresh(profile: Profile): WatchAnswer {
            publisher.expect(profile.id)
            return when (val answer = withTimeoutOrNull(REQUEST_LIMIT) { source.alerts(profile) }) {
                null -> WatchAnswer.Failed(ReadProblem.UNREACHABLE)
                is Outcome.Failure -> WatchAnswer.Failed(answer.error.toProblem())
                is Outcome.Success -> if (publisher.hasWritten(profile.id)) WatchAnswer.Refreshed else NOT_WRITTEN
            }
        }

        // The queue does nothing for a profile without notifications, so the watch gets a refresh of its own.
        internal suspend fun follow(change: ActionEnd.Change) {
            queue.refreshAfterAction(change.profile.id, setOf(change.alert), change.isUndo)
            refresh(change.profile)
        }
    }
