package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertObserver
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isRepetitionOf
import org.dr460nf1r3.dragoneye.core.model.next
import java.time.Clock
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

// Each item costs battery on the watch. The time still stays far from the age that makes the content stale.
private val SAME_CONTENT_FOR = Duration.ofMinutes(10)

/** Writes each answer of Alertmanager for the watch, as far as the app lock permits. */
@Singleton
public class WatchPublisher
    @Inject
    constructor(
        private val items: WatchItems,
        private val sources: WatchSources,
        private val clock: Clock,
    ) : AlertObserver {
        private val wanted = ConcurrentHashMap.newKeySet<ProfileId>()

        /** The reader of the alerts waits for each observer, so this gives up if Google Play services are slow. */
        override suspend fun onAlerts(
            profile: Profile,
            answer: Outcome<List<Alert>>,
        ) {
            withTimeoutOrNull(OUTLET_LIMIT) {
                if (items.outlet.hasWatch()) {
                    items.change { it.publish(profile, answer) }
                } else if (answer == Outcome.Failure(StackError.SignedOut)) {
                    items.forget(profile.id, ReadProblem.SIGNED_OUT)
                }
            }
        }

        /** Writes the next answer for the [profile] also if it is a repetition, because the user asked for it. */
        internal fun expect(profile: ProfileId) {
            wanted += profile
        }

        /** Whether the watch has got the answer that [expect] announced. */
        internal fun hasWritten(profile: ProfileId): Boolean = profile !in wanted

        /**
         * Makes the items equal to the settings and the logins, also after a sign-out that could not do it. Gives the
         * profiles whose alerts the watch still needs.
         */
        internal suspend fun correct(): List<Profile> =
            items.change { outlet ->
                val facts = sources.facts.first()
                val items = outlet.items()
                val complete = if (items == null) outlet.clear(facts) else outlet.correct(items, facts)
                facts.profiles
                    .filter { it.id !in complete }
                    .takeIf { outlet.hasWatch() }
                    .orEmpty()
            }

        // Gives the profiles whose item has all that the watch may know.
        private suspend fun WatchOutlet.correct(
            items: Map<ProfileId, WatchAlerts?>,
            facts: WatchFacts,
        ): Set<ProfileId> {
            val known = facts.profiles.associateBy { it.id }
            items.filter { (id, item) -> id !in known || item == null }.keys.forEach { delete(it) }
            val new =
                known.values.mapNotNull { profile ->
                    items[profile.id]?.let { facts.describe(profile, it.reading.ifSignedIn(profile.id)) }
                }
            new.filter { it != items[it.profile] }.forEach { write(it) }
            return new.filter { facts.isAppLocked || it.content?.details != null }.mapTo(mutableSetOf()) { it.profile }
        }

        // Nobody can say what the items have, so the ones that can have too much go away.
        private suspend fun WatchOutlet.clear(facts: WatchFacts): Set<ProfileId> {
            facts.profiles
                .map { it.id }
                .filter { facts.isAppLocked || !sources.logins.isSignedIn(it) }
                .forEach { delete(it) }
            return emptySet()
        }

        private suspend fun Reading<WatchContent>.ifSignedIn(profile: ProfileId) =
            if (sources.logins.isSignedIn(profile)) this else Reading(problem = ReadProblem.SIGNED_OUT)

        // The user can sign out, choose another Grafana or delete the profile while the answer is on its way. A failure
        // needs the old item, because it keeps the last alerts.
        private suspend fun WatchOutlet.publish(
            reader: Profile,
            answer: Outcome<List<Alert>>,
        ) {
            val facts = sources.facts.first()
            val id = reader.id
            val profile = facts.profiles.find { it.id == id && it.grafanaUrl == reader.grafanaUrl } ?: return
            val valid = if (sources.logins.isSignedIn(id)) answer else Outcome.Failure(StackError.SignedOut)
            val items = items()
            if (items == null && valid is Outcome.Failure && valid.error != StackError.SignedOut) return
            val old = items?.get(id)
            val new = facts.describe(profile, old?.reading.next(valid, clock.instant()) { it.forWatch() })
            val isWorthIt = id in wanted || old == null || !new.isRepetitionOf(old)
            if (isWorthIt && write(new)) wanted -= id
        }

        private fun WatchAlerts.isRepetitionOf(old: WatchAlerts): Boolean =
            copy(reading = old.reading) == old && reading.isRepetitionOf(old.reading, within = SAME_CONTENT_FOR)
    }
