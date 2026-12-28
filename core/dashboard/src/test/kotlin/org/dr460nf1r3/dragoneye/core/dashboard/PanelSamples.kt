package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.serialization.json.JsonObject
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
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

internal val NO_OPTIONS = QueryOptions(maxDataPoints = null, minInterval = null, relativeTime = null, timeShift = null)

internal fun rowOf(
    vararg panels: Panel,
    title: String? = null,
    repeat: String? = null,
): Row = Row(title = title, isCollapsed = false, repeat = repeat, panels = panels.toList())

/** The text type needs no other option, and the engine must not look at the type. */
internal fun panel(
    key: String,
    expression: String = key,
    title: String = "Panel",
    repeat: String? = null,
    query: QueryOptions = NO_OPTIONS,
    grid: GridPosition = GridPosition(x = 0, y = 0, width = 12, height = 6),
): Panel =
    Panel(
        key = PanelKey(key),
        title = title,
        description = null,
        grid = grid,
        targets = listOf(target(expression)),
        query = query,
        fields = FieldRules(FieldOptions(), overrides = emptyList()),
        repeat = repeat,
        scope = VariableSelection(),
        transformations = emptyList(),
        content = PanelContent.Unsupported("sample", PanelContent.Unsupported.Reason.EXTERNAL_PLUGIN),
    )

internal fun target(expression: String): Target =
    Target(
        refId = "A",
        sourceUid = "prom",
        expression = expression,
        legend = null,
        isInstant = false,
        isRange = true,
        format = "time_series",
        minStep = null,
        model = JsonObject(emptyMap()),
    )

internal fun result(value: Double): PanelData {
    val field = Field(name = "Value", labels = emptyMap(), displayName = null, column = Column.Numbers(listOf(value)))
    return PanelData(listOf(Frame(refId = "A", name = null, fields = listOf(field))), errors = emptyMap())
}

internal fun chosen(vararg values: String): VariableValue.Chosen =
    VariableValue.Chosen(values.map { VariableOption(text = it, value = it) })

internal fun selecting(vararg values: Pair<String, VariableValue>): VariableSelection =
    VariableSelection(values.toMap())
