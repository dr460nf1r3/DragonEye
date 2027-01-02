package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Unsupported.Reason
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.QueryOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.RepeatLayout
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.isLogs

internal class PanelParser(
    private val names: DataSourceNames,
    private val hasLoki: Boolean,
) {
    private val targets = TargetParser(names)

    fun parse(
        panel: JsonObject,
        key: PanelKey,
    ): Panel = panelOf(withNewXyOptions(panel), key)

    private fun panelOf(
        panel: JsonObject,
        key: PanelKey,
    ): Panel {
        val targets = targets.parse(panel)
        val content =
            PanelContentParser.parse(panel).withSourceUid(names).shownWith(panel.text("type").orEmpty(), targets)
        return Panel(
            key = key,
            title = panel.text("title").orEmpty(),
            description = panel.filledText("description"),
            grid = panel.gridPosition(),
            targets = targets.takeUnless { content.isWithoutLogs() }.orEmpty(),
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
            transformations = transformationsOf(panel),
            content = content,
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
            links = dataLinksOf(panel),
            id = panel.text("id")?.toLongOrNull(),
        )
    }

    // The profile decides if the app shows log lines at all.
    private fun PanelContent.shownWith(
        type: String,
        targets: List<Target>,
    ): PanelContent =
        when {
            !isLogs -> this
            targets.any { it.loki == null && it.shared == null } -> PanelContent.Unsupported(type, Reason.LOG_SOURCE)
            !hasLoki -> PanelContent.Unsupported(type, Reason.NO_LOKI)
            else -> this
        }

    // Nobody would see the answer, and the snapshot of the dashboard would keep it.
    private fun PanelContent.isWithoutLogs() =
        this is PanelContent.Unsupported && (reason == Reason.LOG_SOURCE || reason == Reason.NO_LOKI)

    private fun fieldsOf(panel: JsonObject): FieldRules {
        val rules = FieldRulesParser.parse(panel.group("fieldConfig"))
        return rules
            .copy(defaults = rules.defaults.withPercentLimits(panel).withWrappedLines(panel))
            .withOldFooter(panel)
    }
}

// Grafana gives this size to a panel without one. Its editor makes a new panel larger.
private const val DEFAULT_WIDTH = 6
private const val DEFAULT_HEIGHT = 3

internal fun JsonObject.gridPosition(): GridPosition =
    group("gridPos").run { positionOf(this, width = whole("w"), height = whole("h")) }

/** The place of a panel in the v2 form. */
internal fun JsonObject.itemPosition(): GridPosition =
    positionOf(this, width = whole("width"), height = whole("height"))

private fun positionOf(
    place: JsonObject,
    width: Int?,
    height: Int?,
) = GridPosition(
    x = place.whole("x") ?: 0,
    y = place.whole("y") ?: 0,
    width = width ?: DEFAULT_WIDTH,
    height = height ?: DEFAULT_HEIGHT,
)
