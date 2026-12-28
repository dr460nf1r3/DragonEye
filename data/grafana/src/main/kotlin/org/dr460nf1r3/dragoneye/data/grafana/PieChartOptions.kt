package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Legend
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Order
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Part
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions

private const val LEGEND = "legend"
private val ORDERS = mapOf("asc" to Order.ASCENDING, "none" to Order.NONE)
private val PARTS = mapOf("name" to Part.NAME, "value" to Part.VALUE, "percent" to Part.PERCENT)

internal fun pieChartOf(
    reduce: ReduceOptions,
    options: JsonObject,
): PieChartContent =
    PieChartContent(
        reduce = reduce,
        isDonut = options.text("pieType") == "donut",
        order = ORDERS[options.text("sort")] ?: Order.DESCENDING,
        labels = partsOf(options.texts("displayLabels")),
        legend = if (LEGEND in options) legendOf(options.group(LEGEND)) else Legend(),
    )

private fun legendOf(legend: JsonObject) =
    Legend(
        isVisible = legend.flag("showLegend") != false && legend.text("displayMode") != "hidden",
        parts = partsOf(legend.texts("values")),
        limit = legend.whole("limit"),
    )

private fun partsOf(names: List<String>): Set<Part> = names.mapNotNull(PARTS::get).toSet()
