package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertObserver
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isRefusal
import org.dr460nf1r3.dragoneye.core.model.isRepetitionOf
import org.dr460nf1r3.dragoneye.core.model.next
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.model.toProblem
import java.time.Clock
import java.time.Duration
import java.time.Instant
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
        private val written = ConcurrentHashMap<ProfileId, Instant>()

        /** Emits at once, and each time that [correct] has something to do. */
        internal val changes: Flow<Unit> = combine(sources.facts, items.owed) { _, _ -> }

        override suspend fun onAlerts(
            profile: Profile,
            answer: Outcome<List<Alert>>,
        ) {
            val isSignedOut = answer == Outcome.Failure(StackError.SignedOut)
            val hasWatch = items.hasWatch()
            if (hasWatch == null) items.oweUpdate(profile.id)
            if (hasWatch == true) {
                val isPublished = items.change { it.publish(profile, answer) }
                if (isPublished == null) items.oweUpdate(profile.id)
                if (isSignedOut && isPublished != true) items.owe(profile.id, ReadProblem.SIGNED_OUT)
            } else if (isSignedOut) {
                items.empty(profile.id, ReadProblem.SIGNED_OUT)
            }
        }

        /** Writes the next answer for the [profile] also if it is a repetition, because the user asked for it. */
        internal fun expect(profile: ProfileId) {
            wanted += profile
        }

        /** The time of the answer that [expect] announced. Null if the watch did not get it. */
        internal fun writtenAt(profile: ProfileId): Instant? = written[profile].takeUnless { profile in wanted }

        /**
         * Makes the items equal to the settings and the logins, also after a sign-out that could not do it. Until the
         * result is done, the watch can have more than it may.
         */
        internal suspend fun correct(): Correction {
            val facts = sources.facts.first()
            val result =
                items.change { outlet ->
                    val written = outlet.items()
                    if (written == null) outlet.clear(facts) else outlet.correct(written, facts)
                }
            val known = facts.profiles.mapTo(mutableSetOf()) { it.id }
            items.payUpdates(items.owed.value.updates - known)
            val lost = items.owed.value.updates
            val unread = facts.profiles.filter { it.id in lost || it.id !in result?.complete.orEmpty() }
            val hasWatch = items.hasWatch()
            return Correction(
                unread = unread.takeIf { hasWatch == true }.orEmpty(),
                isDone = result?.isDone == true && (hasWatch == false || unread.none { it.id in lost }),
            )
        }

        // An item that nothing replaces can have too much for the watch, so it goes away.
        private suspend fun WatchOutlet.correct(
            items: Map<ProfileId, WatchAlerts?>,
            facts: WatchFacts,
        ): Corrected {
            val known = facts.profiles.associateBy { it.id }
            val foreign = items.filter { (id, item) -> id !in known || item == null }.keys
            val isClean = foreign.map { delete(it) }.all { it }
            val new =
                known.values.mapNotNull { profile ->
                    items[profile.id]?.let { facts.describe(profile, it.reading.ifSignedIn(profile.id)) }
                }
            val (written, failed) = new.partition { it == items[it.profile] || write(it) }
            failed.forEach { delete(it.profile) }
            val complete = written.filter { facts.isAppLocked || it.content?.details != null }
            return Corrected(complete.mapTo(mutableSetOf()) { it.profile }, isDone = isClean && failed.isEmpty())
        }

        // Nobody can say what the items have, so the ones that can have too much go away.
        private suspend fun WatchOutlet.clear(facts: WatchFacts): Corrected {
            facts.profiles
                .map { it.id }
                .filter { facts.isAppLocked || sources.logins.check(it) is Outcome.Failure }
                .forEach { delete(it) }
            return Corrected(complete = emptySet(), isDone = false)
        }

        private suspend fun Reading<WatchContent>.ifSignedIn(profile: ProfileId) =
            when (val login = sources.logins.check(profile)) {
                is Outcome.Failure -> Reading(problem = login.error.toProblem())
                is Outcome.Success -> this
            }

        // The user can sign out, choose another Grafana or delete the profile while the answer is on its way. A failure
        // needs the old item, because it keeps the last alerts. A refusal does not keep them.
        private suspend fun WatchOutlet.publish(
            reader: Profile,
            answer: Outcome<List<Alert>>,
        ): Boolean {
            val facts = sources.facts.first()
            val id = reader.id
            val profile = facts.profiles.find { it.id == id && it.grafanaUrl == reader.grafanaUrl } ?: return true
            val valid = sources.logins.check(id).then { answer }
            val written = items()
            val old = written?.get(id)
            val hasUnknownContent = written == null && valid is Outcome.Failure && !valid.error.isRefusal
            val reading = old?.reading.next(valid, clock.instant()) { it.forWatch(profile.hosts) }
            if (hasUnknownContent) items.oweUpdate(id)
            return hasUnknownContent || store(facts.describe(profile, reading), old)
        }

        // False if the item can have something that the watch may not have.
        private suspend fun WatchOutlet.store(
            new: WatchAlerts,
            old: WatchAlerts?,
        ): Boolean {
            val id = new.profile
            val isKnown = id !in wanted && old != null && new.isRepetitionOf(old)
            if (!isKnown && !write(new)) {
                items.oweUpdate(id)
                return new.content != null || delete(id)
            }
            (if (isKnown) old else new).reading.last?.let { written[id] = it.readAt }
            wanted -= id
            items.payUpdates(setOf(id))
            return true
        }

        private fun WatchAlerts.isRepetitionOf(old: WatchAlerts): Boolean =
            copy(reading = old.reading) == old && reading.isRepetitionOf(old.reading, within = SAME_CONTENT_FOR)

        // The complete ones have all that the watch may know.
        private data class Corrected(
            val complete: Set<ProfileId>,
            val isDone: Boolean,
        )
    }
