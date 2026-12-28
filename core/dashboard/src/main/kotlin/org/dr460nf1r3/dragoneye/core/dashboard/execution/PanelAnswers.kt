package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.PanelQueries
import org.dr460nf1r3.dragoneye.core.dashboard.fields.checked
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.ListedPanel.Refusal
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.SharedPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.hasLineVariables
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.StackError.SharedResultMissing.Reason
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.model.then
import javax.inject.Inject

// The width that Grafana gives to a panel that is not on the screen.
private const val HIDDEN_WIDTH = 500

/** The result of one panel as it is drawn, from its queries, the results of other panels and its transformations. */
internal class PanelAnswers
    @Inject
    constructor(
        private val queries: PanelQueries,
        private val requests: PanelRequests,
        private val steps: PanelSteps,
        private val lists: PanelLists,
        private val work: PanelWork,
    ) {
        /** Panels with the same [round] get one answer for the same query. No error of a panel stops the other ones. */
        suspend fun answer(
            panel: Panel,
            view: DashboardView,
            period: QueryPeriod,
            round: QueryRound = QueryRound(),
        ): Outcome<Answer> = work.guarded { read(panel = panel, view = view, period = period, round = round) }

        private suspend fun read(
            panel: Panel,
            view: DashboardView,
            period: QueryPeriod,
            round: QueryRound,
        ): Outcome<Answer> =
            requests.prepare(view, panel, period).then { prepared ->
                val items = view.valuesFor(panel, period)?.let { lists.itemsOf(panel.content, view, it) }
                val result =
                    items?.then { Outcome.Success(RawResult(NO_DATA.copy(items = it), isConfidential = false)) }
                        ?: Context(view, period, round).drawn(panel, prepared)
                result.then { raw ->
                    Outcome.Success(
                        Answer(
                            data = raw.data,
                            range = prepared.request.range,
                            isConfidential = raw.isConfidential,
                            unfiltered = raw.unfiltered,
                        ),
                    )
                }
            }

        /** Why a surface cannot show the [panel], as far as it is known without its data. */
        fun refusalOf(
            panel: Panel,
            view: DashboardView,
            period: QueryPeriod,
        ): Refusal? =
            when {
                canBeConfidential(panel, view, period) -> Refusal.CONFIDENTIAL
                steps.missingIn(view.resolved.transformationsFor(panel)).isNotEmpty() -> Refusal.TRANSFORMATION
                else -> null
            }

        // The panels whose results the panel shows count too.
        private fun canBeConfidential(
            panel: Panel,
            view: DashboardView,
            period: QueryPeriod,
        ): Boolean =
            view.resolved.dashboard.hasLineVariables ||
                view.resolved.sourcesOf(panel).any { source ->
                    val prepared = requests.prepare(view, source, period) as? Outcome.Success
                    prepared != null && source.canBeConfidential(prepared.value.request.targets)
                }

        private suspend fun Context.drawn(
            panel: Panel,
            prepared: PanelRequests.Prepared,
        ): Outcome<RawResult> {
            val problem = view.resolved.sharingProblemOf(panel)
            if (problem != null) return Outcome.Failure(StackError.SharedResultMissing(problem))
            return queried(panel, prepared).then { raw ->
                transformed(panel, raw.data).then { data ->
                    Outcome.Success(raw.copy(data = work.stoppable { panel.checked(data) }))
                }
            }
        }

        private suspend fun Context.queried(
            panel: Panel,
            prepared: PanelRequests.Prepared,
        ): Outcome<RawResult> {
            val request = prepared.request
            val own =
                if (request.targets.isEmpty()) {
                    Outcome.Success(RawResult(NO_DATA, panel.canBeConfidential(emptyList())))
                } else {
                    round.answerTo(request) { queries.run(view.profile, it) }.then { data ->
                        val isConfidential = panel.isConfidential(request.targets, data)
                        Outcome.Success(RawResult(data, isConfidential, prepared.unfiltered))
                    }
                }
            return panel.targets.mapNotNull { it.shared }.fold(own) { result, shared ->
                result.then { raw -> resultOf(shared).then { Outcome.Success(raw + it) } }
            }
        }

        private suspend fun Context.resultOf(shared: SharedPanel): Outcome<RawResult> {
            val source =
                view.resolved.panelWith(shared.id)
                    ?: return Outcome.Failure(StackError.SharedResultMissing(Reason.NO_PANEL))
            return round.resultOf(source.key, shared.hasTransformations, period) {
                with(showing(source)) {
                    requests.prepare(view, source, period).then { queried(source, it) }.then { raw ->
                        if (shared.hasTransformations) {
                            transformed(source, raw.data).then {
                                Outcome.Success(raw.copy(data = it))
                            }
                        } else {
                            Outcome.Success(raw)
                        }
                    }
                }
            }
        }

        private suspend fun Context.transformed(
            panel: Panel,
            data: PanelData,
        ): Outcome<PanelData> =
            steps.transformed(panel = panel, data = data, values = view.valuesFor(panel, period), view = view)

        private class Context(
            val view: DashboardView,
            val period: QueryPeriod,
            val round: QueryRound,
        ) {
            fun showing(panel: Panel): Context =
                Context(view.copy(widths = mapOf(panel.key to HIDDEN_WIDTH) + view.widths), period, round)
        }

        data class Answer(
            val data: PanelData,
            val range: TimeRange,
            val isConfidential: Boolean,
            val unfiltered: List<String>,
        )
    }

private operator fun RawResult.plus(other: RawResult) =
    RawResult(
        data = data + other.data,
        isConfidential = isConfidential || other.isConfidential,
        unfiltered = (unfiltered + other.unfiltered).distinct(),
    )

private val NO_DATA = PanelData(frames = emptyList(), errors = emptyMap())

private operator fun PanelData.plus(other: PanelData): PanelData =
    PanelData(
        frames = frames + other.frames,
        errors = errors + other.errors,
        unsupportedTransformations = unsupportedTransformations + other.unsupportedTransformations,
    )

// The key of a repeated panel has the values of its copy after the ID.
internal fun ResolvedDashboard.panelWith(id: String): Panel? {
    val panels = rows.flatMap { it.panels }
    return panels.find { it.key.value == id } ?: panels.find { it.key.value.startsWith("$id/") }
}
