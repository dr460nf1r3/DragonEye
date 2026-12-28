package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertObserver
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.isRepetitionOf
import org.dr460nf1r3.dragoneye.core.model.next
import java.time.Clock
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds

private val LIMIT = 2.seconds

// Each item costs battery on the watch. The time still stays far from the age that makes the content stale.
private val SAME_CONTENT_FOR = Duration.ofMinutes(10)

/** Writes each answer of Alertmanager for the watch, as far as the app lock permits. */
@Singleton
public class WatchPublisher
    @Inject
    constructor(
        private val outlet: WatchOutlet,
        private val sources: WatchSources,
        private val clock: Clock,
    ) : AlertObserver {
        // The answer and the app lock can change at the same time, and the last item must follow both.
        private val mutex = Mutex()
        private val wanted = ConcurrentHashMap.newKeySet<ProfileId>()

        /** The reader of the alerts waits for each observer, so this gives up if Google Play services are slow. */
        override suspend fun onAlerts(
            profile: Profile,
            answer: Outcome<List<Alert>>,
        ) {
            withTimeoutOrNull(LIMIT) {
                if (outlet.hasWatch()) mutex.withLock { publish(profile.id, answer) }
            }
        }

        /** Writes the next answer for the [profile] also if it is a repetition, because the user asked for it. */
        internal fun expect(profile: ProfileId) {
            wanted += profile
        }

        /** Makes the items equal to the settings, and gives the profiles whose alerts the watch still needs. */
        internal suspend fun correct(): List<Profile> =
            mutex.withLock {
                val facts = sources.facts.first()
                val items = outlet.items()
                val known = facts.profiles.associateBy { it.id }
                items.filter { (id, item) -> id !in known || item == null }.keys.forEach { outlet.delete(it) }
                val new =
                    known.values.mapNotNull { profile ->
                        items[profile.id]?.let { facts.describe(profile, it.reading) }
                    }
                new.filter { it != items[it.profile] }.forEach { outlet.write(it) }

                val complete = new.filter { facts.isAppLocked || it.content?.details != null }
                facts.profiles
                    .filter { profile -> complete.none { it.profile == profile.id } }
                    .takeIf { outlet.hasWatch() }
                    .orEmpty()
            }

        // The user can delete the profile while the answer is on its way.
        private suspend fun publish(
            id: ProfileId,
            answer: Outcome<List<Alert>>,
        ) {
            val facts = sources.facts.first()
            val profile = facts.profiles.find { it.id == id } ?: return
            val old = outlet.items()[id]
            val new = facts.describe(profile, old?.reading.next(answer, clock.instant()) { it.forWatch() })
            if (wanted.remove(id) || old == null || !new.isRepetitionOf(old)) outlet.write(new)
        }

        private fun WatchAlerts.isRepetitionOf(old: WatchAlerts): Boolean =
            copy(reading = old.reading) == old && reading.isRepetitionOf(old.reading, within = SAME_CONTENT_FOR)
    }
