package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.data.NO_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.data.tableOf
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds

private const val DAY = 86_400_000L
internal val BARS = BarChartContent(NO_LEGEND.copy(isVisible = true))
private val PRODUCTS = listOf("apple", "pear", "plum")
private val SOLD = "sold" to listOf(14.0, 19.0, 7.0)
private val RETURNED = "returned" to listOf(2.0, 1.0, 5.0)
internal val LIMITS =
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
        "bars_states" to
            barScene(
                BARS.copy(legend = NO_LEGEND, orientation = Orientation.VERTICAL),
                listOf("web-1", "web-2", "db-1", "backup"),
                "usage" to listOf(41.0, 96.0, 100.0, 2.0),
                options = LIMITS,
            ),
        "bars_axis_titled" to axisScene(Orientation.VERTICAL, Axis(label = "Product")),
        "bars_axis_titled_rows" to axisScene(Orientation.HORIZONTAL, Axis(label = "Product")),
        "bars_axis_hidden" to axisScene(Orientation.VERTICAL, Axis(placement = Axis.Placement.HIDDEN)),
        "bars_axis_hidden_rows" to axisScene(Orientation.HORIZONTAL, Axis(placement = Axis.Placement.HIDDEN)),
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
        "bars_without_names" to PanelScene(samplePanel(BARS), sampleData(tableOf("a" to Column.Numbers(listOf(1.0))))),
        "empty_bars" to PanelScene(samplePanel(BARS), sampleData()),
    )

private fun axisScene(
    orientation: Orientation,
    axis: Axis,
): PanelScene {
    val (names, values) =
        listOf(axis, Axis(label = "Orders")).mapIndexed { index, style ->
            FieldRules.Override(
                matcher = FieldRules.Matcher.ByName(listOf("name", "sold")[index]),
                options = FieldOptions(graph = GraphStyle(axis = style)),
            )
        }
    val scene = barScene(BARS.copy(orientation = orientation), PRODUCTS, SOLD)
    return scene.copy(
        panel = scene.panel.copy(fields = scene.panel.fields.copy(overrides = listOf(names, values))),
    )
}

internal fun dayScene(days: Int): PanelScene =
    PanelScene(
        samplePanel(BARS, title = "Orders"),
        sampleData(
            tableOf(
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
        sampleData(tableOf("name" to Column.Texts(names), *numbers.toTypedArray())),
    )
}
