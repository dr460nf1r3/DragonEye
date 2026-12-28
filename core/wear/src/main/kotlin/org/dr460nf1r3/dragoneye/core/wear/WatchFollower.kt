package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.model.Profile
import javax.inject.Inject
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val FIRST_PAUSE = 1.seconds
private val LONGEST_PAUSE = 15.minutes

/** Keeps the watch equal to the settings of the phone. The [source] must tell the [publisher] each answer. */
public class WatchFollower
    @Inject
    constructor(
        private val publisher: WatchPublisher,
        private val source: AlertSource,
    ) {
        /**
         * Call it at the start of the process, and again for a new watch, but only one at a time. It does not return. A
         * new setting stops the requests of the old one, so the app lock removes the names at once. If Google Play
         * services do not take something, it tries again.
         */
        public suspend fun follow() {
            publisher.changes.collectLatest {
                var pause = FIRST_PAUSE
                var state = publisher.correct()
                while (!state.isDone) {
                    withTimeoutOrNull(pause) {
                        read(state.unread)
                        awaitCancellation()
                    }
                    pause = (pause * 2).coerceAtMost(LONGEST_PAUSE)
                    state = publisher.correct()
                }
                read(state.unread)
            }
        }

        private suspend fun read(profiles: List<Profile>) = profiles.forEach { source.alerts(it) }
    }
