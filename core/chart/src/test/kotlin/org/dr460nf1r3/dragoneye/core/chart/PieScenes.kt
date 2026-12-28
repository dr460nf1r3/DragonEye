package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.data.reduceWith
import org.dr460nf1r3.dragoneye.core.chart.data.seriesOf
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleField
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Legend
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Part
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions

private val ALL_ROWS =
    ReduceOptions(
        calculation = Calculation.Standard.LAST_NOT_NULL,
        isShowingAllValues = true,
        limit = null,
        fields = null,
    )
internal val PIE = PieChartContent(ALL_ROWS)
private val DONUT =
    PIE.copy(
        isDonut = true,
        labels = setOf(Part.PERCENT),
        legend = Legend(parts = setOf(Part.VALUE, Part.PERCENT)),
    )
private val DISKS =
    arrayOf("prometheus" to 52e9, "media" to 31e9, "home" to 18e9, "log" to 6e9, "tmp" to 4e8)

/** The pie charts with the data that an operator would see. */
internal val PIE_SCENES: Map<String, PanelScene> =
    mapOf(
        "pie" to
            pieScene(
                PIE.copy(labels = setOf(Part.NAME, Part.PERCENT)),
                "north" to 17.0,
                "south" to 16.0,
                "west" to 3.0,
            ),
        "pie_donut" to pieScene(DONUT, *DISKS, unit = "bytes"),
        "pie_below_zero" to pieScene(PIE, "in" to 12.0, "out" to -3.0, "rest" to 5.0),
        "pie_many" to
            pieScene(
                DONUT,
                *Array(24) { "a-service-with-a-long-name-$it" to 100.0 - it * 3 },
            ),
        "pie_states" to
            pieScene(PIE.copy(labels = setOf(Part.NAME)), "db" to 90.0, "web" to 60.0, "tmp" to 4.0, options = LIMITS),
        "pie_missing" to calculatedPie(count = 1003),
        "pie_one" to pieScene(PIE.copy(labels = setOf(Part.VALUE)), "up" to 7.0),
        "pie_all_zero" to pieScene(DONUT, "failed" to 0.0, "aborted" to 0.0),
        "pie_error" to
            pieScene(DONUT, *DISKS.take(2).toTypedArray(), unit = "bytes").run {
                copy(data = data.copy(errors = mapOf("B" to "parse error: unexpected end of input")))
            },
        "empty_pie" to PanelScene(samplePanel(PIE), sampleData()),
    )

internal fun pieScene(
    content: PieChartContent,
    vararg values: Pair<String, Double?>,
    unit: String? = null,
    options: FieldOptions = FieldOptions(unit = unit),
) = PanelScene(
    samplePanel(content, options, title = "Share"),
    sampleData(
        Frame(
            refId = "A",
            name = null,
            fields =
                listOf(
                    sampleField("name", Column.Texts(values.map { it.first })),
                    sampleField("value", Column.Numbers(values.map { it.second })),
                ),
        ),
    ),
)

/** A pie with a slice for each of [count] series. */
internal fun calculatedPie(count: Int): PanelScene {
    val series = Array(count) { seriesOf("s$it", listOf(1.0)) }
    return PanelScene(samplePanel(PIE.copy(reduce = reduceWith()), title = "Share"), sampleData(*series))
}
