package org.dr460nf1r3.dragoneye.core.chart.plot

import org.dr460nf1r3.dragoneye.core.chart.PanelScene
import org.dr460nf1r3.dragoneye.core.chart.data.columnOf
import org.dr460nf1r3.dragoneye.core.chart.data.frameOf
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis
import org.dr460nf1r3.dragoneye.core.dashboard.model.TrendContent

private val SPEEDS = List(21) { 1000.0 + it * 250 }

internal val ENGINE_ROWS: Frame =
    frameOf(
        columnOf("rpm", Numbers(SPEEDS)),
        columnOf("torque", Numbers(SPEEDS.map { 200 - (it - 3500) * (it - 3500) / 40_000 })),
        columnOf("power", Numbers(SPEEDS.map { (200 - (it - 3500) * (it - 3500) / 40_000) * it / 9549 })),
    )

/** The torque and the power of an engine at each speed. */
internal fun engine(
    rows: List<Frame> = listOf(ENGINE_ROWS),
    speed: Axis = Axis(label = "Speed"),
    content: TrendContent = TrendContent(SAMPLE_LEGEND, xField = "rpm"),
): PanelScene =
    PanelScene(
        samplePanel(
            content,
            title = "Engine",
            overrides =
                listOf(
                    optionsOf("rpm", FieldOptions(unit = "rotrpm", graph = GraphStyle(axis = speed))),
                    optionsOf("torque", FieldOptions(unit = "Nm")),
                    optionsOf("power", FieldOptions(unit = "kwatt")),
                ),
        ),
        sampleData(*rows.toTypedArray()),
    )

internal fun optionsOf(
    field: String,
    options: FieldOptions,
) = FieldRules.Override(Matcher.ByName(field), options)
