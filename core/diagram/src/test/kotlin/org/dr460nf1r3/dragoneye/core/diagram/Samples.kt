package org.dr460nf1r3.dragoneye.core.diagram

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.QueryOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection

internal fun panelOf(
    content: PanelContent,
    options: FieldOptions = FieldOptions(),
    title: String = "Services",
    grid: GridPosition = GridPosition(x = 0, y = 0, width = 12, height = 8),
) = Panel(
    key = PanelKey("diagram"),
    content = content,
    title = title,
    grid = grid,
    fields = FieldRules(defaults = options, overrides = emptyList()),
    query = QueryOptions(maxDataPoints = null, minInterval = null, relativeTime = null, timeShift = null),
    scope = VariableSelection(emptyMap()),
    targets = emptyList(),
    transformations = emptyList(),
    description = null,
    repeat = null,
)

internal fun dataOf(vararg frames: Frame) = PanelData(frames.asList(), errors = emptyMap())

internal fun fieldOf(
    name: String,
    column: Column,
    options: FieldOptions = FieldOptions(),
) = Field(name = name, labels = emptyMap(), displayName = null, column = column, options = options)

internal fun fieldOf(
    name: String,
    texts: List<String?>,
) = fieldOf(name, Column.Texts(texts))

internal fun fieldOf(
    name: String,
    vararg numbers: Number?,
) = fieldOf(name, Column.Numbers(numbers.map { it?.toDouble() }))
