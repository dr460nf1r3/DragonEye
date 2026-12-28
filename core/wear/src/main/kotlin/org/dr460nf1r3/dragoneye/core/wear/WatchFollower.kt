package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.flow.collectLatest
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import javax.inject.Inject

/** Keeps the watch equal to the settings of the phone. The [source] must tell the [publisher] each answer. */
public class WatchFollower
    @Inject
    constructor(
        private val sources: WatchSources,
        private val publisher: WatchPublisher,
        private val source: AlertSource,
    ) {
        /**
         * Call it at the start of the process, and again for a new watch, but only one at a time. It does not return. A
         * new setting stops the requests of the old one, so the app lock removes the names at once.
         */
        public suspend fun follow() {
            sources.facts.collectLatest {
                publisher.correct().forEach { profile -> source.alerts(profile) }
            }
        }
    }
