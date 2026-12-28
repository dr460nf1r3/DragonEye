package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.toJavaDuration

// A snapshot has one time for all panels, so the results in it must be from about the same time.
private val SNAPSHOT_SPREAD = Duration.ofMinutes(5)
private val LONGEST_REUSE = Duration.ofMinutes(1)

/**
 * The last results of the open dashboard. Each scroll and each resize gives a new view, and most panels of the new
 * view have a result from the view before it.
 */
@Singleton
internal class PanelResults
    @Inject
    constructor() {
        private val current = MutableStateFlow(Session(view = null, isRepeated = false, results = emptyMap()))

        /** Keeps the results of the panels that ask the same in the [view] as before. */
        fun open(view: DashboardView): Session =
            current.updateAndGet { session ->
                Session(view, isRepeated = session.view == view, results = session.resultsFor(view))
            }

        /** An answer for a view that is no longer open does not belong to the results. */
        fun keep(
            view: DashboardView,
            panel: Panel,
            state: PanelState.Ready,
            isConfidential: Boolean,
            takenAt: Instant,
        ) {
            val result =
                Result(
                    state = state,
                    question = view.questionOf(panel),
                    points = view.pointsOf(panel),
                    takenAt = takenAt,
                    isConfidential = isConfidential,
                )
            current.update { session ->
                val isOpen = session.view?.questionOf(panel.key) == result.question
                if (isOpen) {
                    Session(session.view, session.isRepeated, session.results + (panel.key to result))
                } else {
                    session
                }
            }
        }

        fun hasResultOf(view: DashboardView): Boolean =
            current.value.run { results.isNotEmpty() && this.view?.identity() == view.identity() }

        fun snapshot(
            view: DashboardView,
            takenAt: Instant,
            range: TimeRange,
        ): DashboardSnapshot {
            val results =
                current.value.resultsFor(view).filterValues { result ->
                    !result.isConfidential && result.takenAt >= takenAt - SNAPSHOT_SPREAD
                }
            return DashboardSnapshot(
                takenAt = takenAt,
                resolved = view.resolved,
                range = range,
                panels = results.mapValues { (_, result) -> result.state.data }.filterValues { it.canBeKept() },
            )
        }

        data class Result(
            val state: PanelState.Ready,
            val question: PanelQuestion,
            val points: Int,
            val takenAt: Instant,
            val isConfidential: Boolean,
        )

        /** [isRepeated] is true if the screen opened the same view again, which means that the user wants new data. */
        class Session(
            val view: DashboardView?,
            val isRepeated: Boolean,
            val results: Map<PanelKey, Result>,
        ) {
            fun resultsFor(view: DashboardView): Map<PanelKey, Result> =
                results.filter { (key, result) -> view.questionOf(key) == result.question }

            fun canReuse(
                panel: Panel,
                now: Instant,
            ): Boolean {
                val result = results[panel.key]
                val refresh = view?.refresh?.toJavaDuration() ?: LONGEST_REUSE
                return !isRepeated &&
                    result != null &&
                    result.points == view?.pointsOf(panel) &&
                    result.takenAt > now - refresh.coerceAtMost(LONGEST_REUSE)
            }
        }
    }

// An old alert is misleading, and a feed is not data of the stack. A new type of rows has to ask for its place here.
private fun PanelData.canBeKept() = items == null || items is DashboardItems

// The part of a view that decides which results it can show.
internal fun DashboardView.identity(): Any = Triple(profile, resolved, window)
