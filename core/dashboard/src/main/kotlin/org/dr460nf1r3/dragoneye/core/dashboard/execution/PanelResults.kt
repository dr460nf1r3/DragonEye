package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import org.dr460nf1r3.dragoneye.core.dashboard.kept.panelsFor
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isDenial
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.toJavaDuration

private val LONGEST_REUSE = Duration.ofMinutes(1)

/**
 * The last results of the open dashboard. Each scroll and each resize gives a new view, and most panels of the new
 * view have a result from the view before it.
 */
@Singleton
internal class PanelResults
    @Inject
    constructor() : ProfileData {
        private val current = MutableStateFlow(NOTHING)
        private val kept = MutableStateFlow<Pair<Profile, DashboardSnapshot>?>(null)

        /** Forgets the results if the [view] shows another dashboard, other values or another time window. */
        fun open(view: DashboardView): Session =
            current.updateAndGet { session ->
                val isSame = session.view?.identity() == view.identity()
                Session(
                    view = view,
                    isRepeated = session.view == view,
                    results = if (isSame) session.results else keptResults(view),
                    fills = if (isSame) session.fills else emptyMap(),
                    problems = if (isSame) session.problems else emptyMap(),
                )
            }

        fun keep(
            view: DashboardView,
            panel: PanelKey,
            result: Result,
        ) = change(view) { it.with(results = it.results + (panel to result), problems = it.problems - panel) }

        /** After a refusal, the results do not have the earlier answer any more. */
        fun noteProblem(
            view: DashboardView,
            panel: PanelKey,
            error: StackError,
        ) {
            if (error.isDenial) kept.update { it?.copy(second = it.second.run { copy(panels = panels - panel) }) }
            change(view) { session ->
                val results = if (error.isDenial) session.results - panel else session.results
                session.with(results = results, problems = session.problems + (panel to error))
            }
        }

        /** The screen can still be open. Its next answer is then for a view that is not open here. */
        override suspend fun forget(
            profile: ProfileId,
            end: ProfileEnd,
        ) {
            current.update { if (it.view?.run { this.profile.id } == profile) NOTHING else it }
            kept.update { last -> last.takeUnless { it?.run { first.id } == profile } }
        }

        /** The [snapshot] fills the gaps of the same dashboard, so the next one does not lose what this one has. */
        fun remember(
            profile: Profile,
            snapshot: DashboardSnapshot,
        ) {
            kept.value = profile to snapshot
        }

        /** Null if the [view] is no longer open. */
        fun session(view: DashboardView): Session? = current.value.takeIf { it.view?.identity() == view.identity() }

        /** Notes that the fill asked for the [panel], also without a result. */
        fun noteFill(
            view: DashboardView,
            panel: PanelKey,
            time: Instant,
        ) = change(view) { it.with(fills = it.fills + (panel to time)) }

        // An answer for a view that is no longer open does not belong to the results.
        private fun change(
            view: DashboardView,
            next: (Session) -> Session,
        ) {
            current.update { if (it.view?.identity() == view.identity()) next(it) else it }
        }

        private fun keptResults(view: DashboardView): Map<PanelKey, Result> {
            val snapshot = kept.value?.takeIf { it.first == view.profile }?.second
            return snapshot?.panelsFor(view.resolved, view.window).orEmpty().mapValues { (_, panel) ->
                Result(PanelState.Ready(panel.data, panel.range, panel.readAt), points = UNKNOWN)
            }
        }

        data class Result(
            val state: PanelState.Ready,
            /** The points that the query asked for. */
            val points: Int,
        )

        /** [isRepeated] is true if the screen opened the same view again, which means that the user wants new data. */
        class Session(
            val view: DashboardView?,
            val isRepeated: Boolean,
            val results: Map<PanelKey, Result>,
            val fills: Map<PanelKey, Instant> = emptyMap(),
            /** The error of the last attempt, for each panel whose last attempt failed. */
            val problems: Map<PanelKey, StackError> = emptyMap(),
        ) {
            fun with(
                results: Map<PanelKey, Result> = this.results,
                fills: Map<PanelKey, Instant> = this.fills,
                problems: Map<PanelKey, StackError> = this.problems,
            ) = Session(
                view = view,
                isRepeated = isRepeated,
                results = results,
                fills = fills,
                problems = problems,
            )

            /** True if the panel has neither a result nor an attempt of the fill after the [oldest] time. */
            fun needsFill(
                panel: PanelKey,
                oldest: Instant,
            ): Boolean {
                val last = listOfNotNull(fills[panel], results[panel]?.run { state.readAt }).maxOrNull()
                return last == null || last <= oldest
            }

            fun canReuse(
                panel: Panel,
                now: Instant,
            ): Boolean {
                val result = results[panel.key]
                val refresh = view?.refresh?.toJavaDuration() ?: LONGEST_REUSE
                return !isRepeated &&
                    result != null &&
                    result.points == view?.pointsOf(panel) &&
                    result.state.readAt > now - refresh.coerceAtMost(LONGEST_REUSE)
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
