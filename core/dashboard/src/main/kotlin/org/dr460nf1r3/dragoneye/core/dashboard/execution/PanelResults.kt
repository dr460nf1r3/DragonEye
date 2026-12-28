package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import org.dr460nf1r3.dragoneye.core.dashboard.logs.isFromLoki
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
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

        /** Forgets the results if the [view] shows another dashboard, other values or another time window. */
        fun open(view: DashboardView): Session =
            current.updateAndGet { session ->
                val isSame = session.view?.identity() == view.identity()
                Session(view, isRepeated = session.view == view, results = if (isSame) session.results else emptyMap())
            }

        /** An answer for a view that is no longer open does not belong to the results. */
        fun keep(
            view: DashboardView,
            panel: PanelKey,
            result: Result,
        ) {
            current.update { session ->
                val isSame = session.view?.identity() == view.identity()
                if (isSame) Session(session.view, session.isRepeated, session.results + (panel to result)) else session
            }
        }

        fun snapshot(
            view: DashboardView,
            takenAt: Instant,
            range: TimeRange,
        ): DashboardSnapshot {
            val panels =
                view.resolved.rows
                    .flatMap { it.panels }
                    .associateBy { it.key }
            val results =
                current.value.results.filter { (key, result) ->
                    val isRecent = result.takenAt >= takenAt - SNAPSHOT_SPREAD
                    isRecent && panels[key]?.hasLogLines(result.state.data) == false
                }
            return DashboardSnapshot(
                takenAt = takenAt,
                resolved = view.resolved,
                range = range,
                panels = results.mapValues { (_, result) -> result.state.data },
            )
        }

        data class Result(
            val state: PanelState.Ready,
            val points: Int,
            val takenAt: Instant,
        )

        /** [isRepeated] is true if the screen opened the same view again, which means that the user wants new data. */
        class Session(
            val view: DashboardView?,
            val isRepeated: Boolean,
            val results: Map<PanelKey, Result>,
        ) {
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

// A log line is data of the user, so the device must not store one. An expression gives the lines of a query under its
// own name, so each text of a panel with a Loki query counts.
private fun Panel.hasLogLines(data: PanelData): Boolean {
    val hasLokiQuery = targets.any { it.loki != null }
    return content is PanelContent.Logs ||
        data.frames.any { frame ->
            if (hasLokiQuery) frame.fields.any { it.column is Column.Texts } else frame.isFromLoki()
        }
}

// The part of a view that decides which results it can show.
private fun DashboardView.identity() = Triple(profile, resolved, window)
