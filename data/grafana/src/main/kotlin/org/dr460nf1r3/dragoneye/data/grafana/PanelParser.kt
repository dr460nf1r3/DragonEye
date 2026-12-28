package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.QueryOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.RepeatLayout
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection

internal class PanelParser(
    names: DataSourceNames,
) {
    private val targets = TargetParser(names)

    fun parse(
        panel: JsonObject,
        key: PanelKey,
    ): Panel =
        Panel(
            key = key,
            title = panel.text("title").orEmpty(),
            description = panel.filledText("description"),
            grid = panel.gridPosition(),
            targets = targets.parse(panel),
            query =
                QueryOptions(
                    maxDataPoints = panel.whole("maxDataPoints"),
                    minInterval = panel.filledText("interval"),
                    relativeTime = panel.filledText("timeFrom"),
                    timeShift = panel.filledText("timeShift"),
                ),
            fields = fieldsOf(panel),
            repeat = panel.filledText("repeat"),
            scope = VariableSelection(),
            hasTransformations = panel.groups("transformations").any { it.flag("disabled") != true },
            content = PanelContentParser.parse(panel),
            repeatLayout =
                RepeatLayout(
                    isVertical = panel.text("repeatDirection") == "v",
                    perRow = panel.whole("maxPerRow")?.takeIf { it > 0 } ?: RepeatLayout().perRow,
                ),
            timeZone =
                panel
                    .group("options")
                    .texts("timezone")
                    .firstOrNull()
                    ?.takeIf { it.isNotEmpty() }
                    ?.let(::zoneOf),
            id = panel.text("id")?.toLongOrNull(),
        )

    private fun fieldsOf(panel: JsonObject): FieldRules {
        val rules = FieldRulesParser.parse(panel.group("fieldConfig"))
        return rules.copy(defaults = rules.defaults.withPercentLimits(panel)).withOldFooter(panel)
    }
}

// Grafana gives this size to a panel without a position.
private const val DEFAULT_WIDTH = 12
private const val DEFAULT_HEIGHT = 8

internal fun JsonObject.gridPosition(): GridPosition {
    val grid = group("gridPos")
    return GridPosition(
        x = grid.whole("x") ?: 0,
        y = grid.whole("y") ?: 0,
        width = grid.whole("w") ?: DEFAULT_WIDTH,
        height = grid.whole("h") ?: DEFAULT_HEIGHT,
    )
}
