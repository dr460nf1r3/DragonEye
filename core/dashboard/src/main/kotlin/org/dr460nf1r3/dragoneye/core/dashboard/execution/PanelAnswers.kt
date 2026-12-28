package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.dashboard.DeviceZone
import org.dr460nf1r3.dragoneye.core.dashboard.GrafanaFiles
import org.dr460nf1r3.dragoneye.core.dashboard.PanelQueries
import org.dr460nf1r3.dragoneye.core.dashboard.PanelTransformer
import org.dr460nf1r3.dragoneye.core.dashboard.fields.checked
import org.dr460nf1r3.dragoneye.core.dashboard.geo.GeoFiles
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.withTexts
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.ListedPanel.Refusal
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.SharedPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.dr460nf1r3.dragoneye.core.dashboard.model.toZoneId
import org.dr460nf1r3.dragoneye.core.dashboard.model.zoneOf
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.dashboard.time.invalidPeriod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.StackError.SharedResultMissing.Reason
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.model.then
import javax.inject.Inject

// The width that Grafana gives to a panel that is not on the screen.
private const val HIDDEN_WIDTH = 500

private const val FIELD_LOOKUP = "fieldLookup"

/** The result of one panel as it is drawn, from its queries, the results of other panels and its transformations. */
internal class PanelAnswers
    @Inject
    constructor(
        private val queries: PanelQueries,
        private val transformer: PanelTransformer,
        private val lists: PanelLists,
        private val files: GrafanaFiles,
        private val threads: CalculationThreads,
        private val device: DeviceZone,
    ) {
        /** Panels with the same [round] get one answer for the same query. */
        suspend fun answer(
            panel: Panel,
            view: DashboardView,
            period: QueryPeriod,
            round: QueryRound = QueryRound(),
        ): Outcome<Answer> {
            val request = view.requestFor(panel, period) ?: return Outcome.Failure(invalidPeriod(view.window))
            val items = view.valuesFor(panel, period)?.let { lists.itemsOf(panel.content, view, it) }
            val result =
                items?.then { Outcome.Success(RawResult(NO_DATA.copy(items = it), isConfidential = false)) }
                    ?: Context(view, period, round).drawn(panel)
            return result.then { raw ->
                Outcome.Success(
                    Answer(
                        data = raw.data,
                        range = request.range,
                        points = request.maxDataPoints,
                        isConfidential = raw.isConfidential,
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
                view.canBeConfidential(panel, period) -> Refusal.CONFIDENTIAL
                transformer.missingIn(view.resolved.transformationsFor(panel)).isNotEmpty() -> Refusal.TRANSFORMATION
                else -> null
            }

        private suspend fun Context.drawn(panel: Panel): Outcome<RawResult> =
            queried(panel, path = listOf(panel.key)).then { raw ->
                transformed(panel, raw.data).then { data ->
                    Outcome.Success(raw.copy(data = threads.stoppable { panel.checked(data) }))
                }
            }

        private suspend fun Context.queried(
            panel: Panel,
            path: List<PanelKey>,
        ): Outcome<RawResult> {
            val request = view.requestFor(panel, period)
            val ambiguous = view.valuesFor(panel, period)?.let(panel::ambiguousVariable)
            val own =
                when {
                    request == null -> {
                        Outcome.Failure(invalidPeriod(view.window))
                    }

                    ambiguous != null -> {
                        Outcome.Failure(StackError.SeveralValues(ambiguous))
                    }

                    request.targets.isEmpty() -> {
                        Outcome.Success(RawResult(NO_DATA, panel.canBeConfidential(emptyList())))
                    }

                    else -> {
                        round.answerTo(request) { queries.run(view.profile, it) }.then {
                            Outcome.Success(panel.raw(it, request))
                        }
                    }
                }
            return panel.targets.mapNotNull { it.shared }.fold(own) { result, shared ->
                result.then { raw -> resultOf(shared, path).then { Outcome.Success(raw + it) } }
            }
        }

        private suspend fun Context.resultOf(
            shared: SharedPanel,
            path: List<PanelKey>,
        ): Outcome<RawResult> {
            val source = view.resolved.panelWith(shared.id)
            return when {
                source == null -> {
                    Outcome.Failure(StackError.SharedResultMissing(Reason.NO_PANEL))
                }

                source.key in path -> {
                    Outcome.Failure(StackError.SharedResultMissing(Reason.CIRCLE))
                }

                else -> {
                    with(showing(source)) {
                        queried(source, path + source.key)
                            .then { raw ->
                                if (shared.hasTransformations) {
                                    transformed(source, raw.data).then { Outcome.Success(raw.copy(data = it)) }
                                } else {
                                    Outcome.Success(raw)
                                }
                            }
                    }
                }
            }
        }

        // The data of a source with an unknown transformation is not what the other transformations expect.
        private suspend fun Context.transformed(
            panel: Panel,
            data: PanelData,
        ): Outcome<PanelData> {
            val values = view.valuesFor(panel, period)
            return if (values == null || panel.transformations.isEmpty() ||
                data.unsupportedTransformations.isNotEmpty()
            ) {
                Outcome.Success(data)
            } else {
                val transformations = panel.transformations.map { it.with(values) }
                val zones = zonesOf(panel).copy(tables = tablesFor(transformations))
                threads.stoppable { transformer.transform(data, transformations, zones) }
            }
        }

        private suspend fun Context.tablesFor(transformations: List<Transformation>): Map<String, String> {
            val lookups = transformations.filter { it.id == FIELD_LOOKUP }
            val paths =
                lookups.mapTo(linkedSetOf()) { lookup ->
                    GeoFiles.gazetteerPath((lookup.options["gazetteer"] as? JsonPrimitive)?.contentOrNull)
                }
            return paths
                .mapNotNull { path -> (files.text(view.profile, path) as? Outcome.Success)?.run { path to value } }
                .toMap()
        }

        private fun Context.zonesOf(panel: Panel): PanelTransformer.Zones {
            val own = device.current()
            return PanelTransformer.Zones(
                panel =
                    view.resolved.dashboard
                        .zoneOf(panel)
                        .toZoneId(own),
                device = own,
            )
        }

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
            val points: Int,
            val isConfidential: Boolean,
        )
    }

private operator fun RawResult.plus(other: RawResult) =
    RawResult(data + other.data, isConfidential || other.isConfidential)

private fun Panel.raw(
    data: PanelData,
    request: PanelRequest,
) = RawResult(data, isConfidential(request.targets, data))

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

private fun Transformation.with(values: Interpolation): Transformation =
    copy(options = options.withTexts(values::plain), filter = filter?.withTexts(values::plain))
