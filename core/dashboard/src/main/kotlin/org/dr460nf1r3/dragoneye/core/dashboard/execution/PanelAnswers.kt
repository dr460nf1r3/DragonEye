package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.dashboard.DeviceZone
import org.dr460nf1r3.dragoneye.core.dashboard.PanelQueries
import org.dr460nf1r3.dragoneye.core.dashboard.PanelTransformer
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.dr460nf1r3.dragoneye.core.dashboard.model.toZoneId
import org.dr460nf1r3.dragoneye.core.dashboard.model.zoneOf
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.dashboard.time.invalidPeriod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.model.then
import javax.inject.Inject

/** The result of one panel as it is drawn, from its queries and its transformations. */
internal class PanelAnswers
    @Inject
    constructor(
        private val queries: PanelQueries,
        private val transformer: PanelTransformer,
        private val threads: CalculationThreads,
        private val device: DeviceZone,
    ) {
        suspend fun answer(
            panel: Panel,
            view: DashboardView,
            period: QueryPeriod,
        ): Outcome<Answer> {
            val request = view.requestFor(panel, period)
            val values = view.valuesFor(panel, period)
            if (request == null || values == null) return Outcome.Failure(invalidPeriod(view.window))
            return queries
                .run(view.profile, request)
                .then { data -> transformed(data, panel.transformations.map { it.with(values) }, zonesOf(panel, view)) }
                .then { data -> Outcome.Success(Answer(data, request.range, request.maxDataPoints)) }
        }

        private suspend fun transformed(
            data: PanelData,
            transformations: List<Transformation>,
            zones: PanelTransformer.Zones,
        ): Outcome<PanelData> =
            if (transformations.isEmpty()) {
                Outcome.Success(data)
            } else {
                threads.calculate { transformer.transform(data, transformations, zones) }
            }

        private fun zonesOf(
            panel: Panel,
            view: DashboardView,
        ): PanelTransformer.Zones {
            val own = device.current()
            return PanelTransformer.Zones(
                panel =
                    view.resolved.dashboard
                        .zoneOf(panel)
                        .toZoneId(own),
                device = own,
            )
        }

        data class Answer(
            val data: PanelData,
            val range: TimeRange,
            val points: Int,
        )
    }

private fun Transformation.with(values: Interpolation): Transformation =
    copy(options = options.with(values), filter = filter?.with(values))

private fun JsonObject.with(values: Interpolation) = JsonObject(mapValues { (_, value) -> value.replaced(values) })

private fun JsonElement.replaced(values: Interpolation): JsonElement =
    when (this) {
        is JsonObject -> with(values)
        is JsonArray -> JsonArray(map { it.replaced(values) })
        is JsonPrimitive -> if (isString) JsonPrimitive(values.plain(content)) else this
    }
