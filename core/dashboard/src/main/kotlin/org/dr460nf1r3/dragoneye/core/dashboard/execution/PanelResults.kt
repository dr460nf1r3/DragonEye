package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.dashboard.kept.after
import org.dr460nf1r3.dragoneye.core.dashboard.kept.panelsFor
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardEvents
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isEndOfEarlierValue
import org.dr460nf1r3.dragoneye.core.model.ownerOf
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.toKotlinDuration

private val LONGEST_REUSE = 1.minutes

/**
 * The last results of the open dashboard. Each scroll and each resize gives a new view, and most panels of the new
 * view have a result from the view before it.
 */
@Singleton
internal class PanelResults
    @Inject
    constructor(
        private val periods: DashboardPeriods,
        /** Null for the results of one run, which nobody else sees. */
        private val owners: ProfileOwners?,
    ) : ProfileData {
        private val current = MutableStateFlow(NOTHING)
        private val turn = Mutex()
        private val kept = MutableStateFlow<Pair<Profile, DashboardSnapshot>?>(null)

        // The events can be ready before the panels, so they do not belong to the session.
        private val events = MutableStateFlow<Pair<DashboardView, DashboardEvents>?>(null)

        /** Keeps the results of the panels that ask the same in the [view] as before. */
        fun open(view: DashboardView): Session =
            current.updateAndGet { session ->
                val isSame = session.view?.identity() == view.identity()
                val same = if (isSame) session else session.answering(view)
                Session(
                    view = view,
                    isRepeated = session.view == view,
                    results = if (isSame) same.results else keptResults(view) + same.results,
                    fills = same.fills,
                    problems = same.problems,
                )
            }

        fun keep(
            view: DashboardView,
            panel: PanelKey,
            result: Result,
        ) = change(view, panel) { session ->
            val marked = result.copy(mark = periods.mark())
            session.with(results = session.results + (panel to marked), problems = session.problems - panel)
        }

        /** The results do not have an earlier answer any more that the [error] ends. */
        fun noteProblem(
            view: DashboardView,
            panel: PanelKey,
            error: StackError,
        ) {
            if (error.isEndOfEarlierValue) {
                kept.update {
                    it?.copy(second = it.second.run { copy(panels = panels - panel) })
                }
            }
            change(view, panel) { session ->
                val results = if (error.isEndOfEarlierValue) session.results - panel else session.results
                session.with(results = results, problems = session.problems + (panel to error))
            }
        }

        /** The screen can still be open. Its next answer is then for a view that is not open here. */
        override suspend fun forget(
            profile: ProfileId,
            end: ProfileEnd,
        ): Outcome<Unit> {
            current.update { if (it.view?.run { this.profile.id } == profile) NOTHING else it }
            turn.withLock {
                kept.update { last -> last.takeUnless { it?.run { first.id } == profile } }
                events.update { last -> last.takeUnless { it?.run { first.profile.id } == profile } }
            }
            return Outcome.Success(Unit)
        }

        /** The [snapshot] fills the gaps of the same dashboard, so the next one does not lose what this one has. */
        suspend fun remember(
            profile: Profile,
            snapshot: DashboardSnapshot,
        ) {
            turn.withLock {
                if (owners == null || owners.ownerOf(profile) != null) kept.value = profile to snapshot
            }
        }

        /** True if the [answer] changed something. The one for [onlyPanel] does not replace what the others have. */
        suspend fun keepEvents(
            view: DashboardView,
            answer: DashboardEvents,
            onlyPanel: PanelKey? = null,
        ): Boolean =
            turn.withLock {
                val before = eventsOf(view)
                val all = answer.after(before, isPart = onlyPanel != null)
                val isNew = all != before && (owners == null || owners.ownerOf(view.profile) != null)
                if (isNew) events.value = view to all
                isNew
            }

        /** Null if nothing gave the events of the [view] yet. */
        fun eventsOf(view: DashboardView): DashboardEvents? =
            events.value?.takeIf { it.first.identity() == view.identity() }?.second

        /** Null if the [view] is no longer open. */
        fun session(view: DashboardView): Session? = current.value.takeIf { it.view?.identity() == view.identity() }

        /** Notes that the fill asked for the [panel], also without a result. */
        fun noteFill(
            view: DashboardView,
            panel: PanelKey,
        ) = change(view, panel) { it.with(fills = it.fills + (panel to periods.mark())) }

        // An answer to a question that no open panel asks does not belong to the results.
        private fun change(
            view: DashboardView,
            panel: PanelKey,
            next: (Session) -> Session,
        ) {
            val question = view.questionOf(panel)
            current.update { if (it.view?.questionOf(panel) == question) next(it) else it }
        }

        private fun keptResults(view: DashboardView): Map<PanelKey, Result> {
            val snapshot = kept.value?.takeIf { it.first == view.profile }?.second
            return snapshot?.panelsFor(view).orEmpty().mapValues { (_, panel) ->
                Result(
                    panel.toState(),
                    points = UNKNOWN,
                    isConfidential = false,
                )
            }
        }

        data class Result(
            val state: PanelState.Ready,
            /** The points that the query asked for. */
            val points: Int,
            /** True if the answer, or one that it uses, has a part of a log line or a span. */
            val isConfidential: Boolean,
            /** The time of the answer, or null if it is from another process. */
            val mark: TimeMark? = null,
        )

        /** [isRepeated] is true if the screen opened the same view again, which means that the user wants new data. */
        class Session(
            val view: DashboardView?,
            val isRepeated: Boolean,
            val results: Map<PanelKey, Result>,
            val fills: Map<PanelKey, TimeMark> = emptyMap(),
            /** The error of the last attempt, for each panel whose last attempt failed. */
            val problems: Map<PanelKey, StackError> = emptyMap(),
        ) {
            fun with(
                results: Map<PanelKey, Result> = this.results,
                fills: Map<PanelKey, TimeMark> = this.fills,
                problems: Map<PanelKey, StackError> = this.problems,
            ) = Session(
                view = view,
                isRepeated = isRepeated,
                results = results,
                fills = fills,
                problems = problems,
            )

            /** Without what belongs to a panel that asks something else in the next [view]. */
            fun answering(view: DashboardView): Session {
                val same =
                    (results.keys + fills.keys + problems.keys).filterTo(mutableSetOf()) { key ->
                        view.asksAsIn(this.view, key)
                    }
                return with(
                    results = results.filterKeys(same::contains),
                    fills = fills.filterKeys(same::contains),
                    problems = problems.filterKeys(same::contains),
                )
            }

            /**
             * True if the panel has neither a result nor an attempt of the fill since the [pause]. A result of another
             * process only has the time of the clock of the phone, and a time after [now] says nothing.
             */
            fun needsFill(
                panel: PanelKey,
                pause: Duration,
                now: Instant,
            ): Boolean {
                val result = results[panel]
                val ages =
                    listOfNotNull(
                        fills[panel]?.elapsedNow(),
                        result?.run { mark?.elapsedNow() ?: state.ageAt(now) },
                    )
                return ages.none { it < pause }
            }

            fun canReuse(panel: Panel): Boolean {
                val result = results[panel.key]
                val age = result?.mark?.elapsedNow()
                val longest = view?.refresh?.coerceAtMost(LONGEST_REUSE) ?: LONGEST_REUSE
                return !isRepeated && age != null && result.points == view?.pointsOf(panel) && age < longest
            }
        }
    }

// A kept result never counts as an answer for the width of the screen.
private const val UNKNOWN = 0

private val NOTHING = PanelResults.Session(view = null, isRepeated = false, results = emptyMap())

// The part of a view that decides which results it can show.
private fun DashboardView.identity(): Any {
    val dashboard = resolved.dashboard.copy(isStarred = false)
    return Triple(profile, resolved.copy(dashboard = dashboard), window)
}

private fun PanelState.Ready.ageAt(now: Instant): Duration? =
    java.time.Duration
        .between(readAt, now)
        .toKotlinDuration()
        .takeUnless { it.isNegative() }
