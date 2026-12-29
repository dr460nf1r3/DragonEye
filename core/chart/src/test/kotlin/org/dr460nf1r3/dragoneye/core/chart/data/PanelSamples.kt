package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions

internal val NO_LEGEND = LegendOptions(isVisible = false, isTable = false, calculations = emptyList())
internal val TIME_SERIES = PanelContent.TimeSeries(NO_LEGEND)

internal fun panelOf(
    content: PanelContent = TIME_SERIES,
    options: FieldOptions = FieldOptions(),
    overrides: List<FieldRules.Override> = emptyList(),
    title: String = "Panel",
) = samplePanel(content = content, options = options, title = title, overrides = overrides)

internal fun dataOf(vararg frames: Frame) = PanelData(frames.toList(), errors = emptyMap())

/** A series of Prometheus with one sample for each value, [step] milliseconds apart. */
internal fun seriesOf(
    name: String,
    values: List<Double?>,
    step: Long = 10,
) = Frame(
    refId = "A",
    name = null,
    fields = listOf(timesOf(values.size, step), columnOf(name, Column.Numbers(values))),
)

internal fun timesOf(
    size: Int,
    step: Long = 10,
) = columnOf("Time", Column.Times(List(size) { it * step }))

internal fun columnOf(
    name: String,
    column: Column,
) = Field(name = name, labels = emptyMap(), displayName = null, column = column)

/** The answer of a query that has a table. */
internal fun tableOf(vararg columns: Pair<String, Column>) =
    Frame(refId = "A", name = null, fields = columns.map { (name, column) -> columnOf(name, column) })

internal fun fieldsOf(
    vararg frames: Frame,
    panel: Panel = panelOf(),
) = panelFields(panel, dataOf(*frames), ENGLISH_UTC)

internal fun reduceWith(
    calculation: Calculation = Calculation.Standard.LAST_NOT_NULL,
    isShowingAllValues: Boolean = false,
    limit: Int? = null,
    fields: String? = null,
) = ReduceOptions(calculation = calculation, isShowingAllValues = isShowingAllValues, limit = limit, fields = fields)

internal fun frameOf(vararg columns: Field) = Frame(refId = "A", name = null, fields = columns.toList())
