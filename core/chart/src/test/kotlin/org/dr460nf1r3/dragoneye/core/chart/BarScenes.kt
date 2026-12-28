package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.data.NO_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleField
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds

private const val DAY = 86_400_000L
internal val BARS = BarChartContent(NO_LEGEND.copy(isVisible = true))
private val PRODUCTS = listOf("apple", "pear", "plum")
private val SOLD = "sold" to listOf(14.0, 19.0, 7.0)
private val RETURNED = "returned" to listOf(2.0, 1.0, 5.0)
private val LIMITS =
    FieldOptions(
        unit = "percent",
        color = FieldColor("thresholds", null),
        thresholds =
            Thresholds(Thresholds.Mode.ABSOLUTE, listOf(Thresholds.Step(null, "green"), Thresholds.Step(80.0, "red"))),
        graph = GraphStyle(thresholds = GraphStyle.ThresholdStyle.LINE),
    )

/** The bar charts with the data that an operator would see. */
internal val BAR_SCENES: Map<String, PanelScene> =
    mapOf(
        "bars" to barScene(BARS, PRODUCTS, SOLD, RETURNED),
        "bars_stacked" to
            barScene(
                BARS
                    .copy(
                        stacking = Mode.NORMAL,
                        legend = BARS.legend.copy(calculations = listOf(Calculation.Standard.SUM)),
                    ),
                PRODUCTS,
                SOLD,
                RETURNED,
            ),
        "bars_percent" to
            barScene(
                BARS.copy(stacking = Mode.PERCENT, orientation = Orientation.HORIZONTAL),
                PRODUCTS,
                SOLD,
                RETURNED,
            ),
        "bars_hosts" to
            barScene(
                BARS.copy(legend = NO_LEGEND),
                List(24) { "a-host-with-a-long-name-$it" },
                "usage" to List(24) { 97.0 - it * 3 },
                options = LIMITS,
            ),
        "bars_days" to dayScene(days = 40),
        "bars_below_zero" to
            barScene(
                BARS.copy(orientation = Orientation.VERTICAL, valueVisibility = ValueVisibility.ALWAYS, radius = 0.5),
                PRODUCTS,
                "change" to listOf(4.0, -3.0, 1.5),
            ),
        "bars_one" to barScene(BARS, listOf("only"), "value" to listOf(3.0)),
        "bars_error" to
            barScene(BARS, PRODUCTS, SOLD, RETURNED).run {
                copy(data = data.copy(errors = mapOf("B" to "parse error: unexpected end of input")))
            },
        "bars_without_names" to PanelScene(samplePanel(BARS), sampleData(frameOf("a" to Column.Numbers(listOf(1.0))))),
        "empty_bars" to PanelScene(samplePanel(BARS), sampleData()),
    )

internal fun dayScene(days: Int): PanelScene =
    PanelScene(
        samplePanel(BARS, title = "Orders"),
        sampleData(
            frameOf(
                "Time" to Column.Times(List(days) { it * DAY }),
                "orders" to Column.Numbers(List(days) { 20.0 + it % 7 * 5 }),
            ),
        ),
    )

internal fun barScene(
    content: BarChartContent,
    names: List<String>,
    vararg values: Pair<String, List<Double?>>,
    options: FieldOptions = FieldOptions(),
): PanelScene {
    val numbers = values.map { (name, column) -> name to Column.Numbers(column) }
    return PanelScene(
        samplePanel(content, options, title = "Orders"),
        sampleData(frameOf("name" to Column.Texts(names), *numbers.toTypedArray())),
    )
}

private fun frameOf(vararg columns: Pair<String, Column>) =
    Frame(refId = "A", name = null, fields = columns.map { (name, column) -> sampleField(name, column) })
