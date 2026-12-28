package org.dr460nf1r3.dragoneye.core.chart.sample

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.DisplayMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat.ColorMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.TextMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.QueryOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Step
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection

private const val WARNING = 70.0
private const val CRITICAL = 90.0

internal val SAMPLE_LEGEND = LegendOptions(isVisible = true, isTable = false, calculations = emptyList())
internal val SAMPLE_REDUCE =
    ReduceOptions(
        calculation = Calculation.Standard.LAST_NOT_NULL,
        isShowingAllValues = false,
        limit = null,
        fields = null,
    )
internal val SAMPLE_THRESHOLDS =
    Thresholds(Mode.ABSOLUTE, listOf(Step(null, "green"), Step(WARNING, "yellow"), Step(CRITICAL, "red")))
internal val SAMPLE_LOAD = FieldOptions(unit = "percent", min = 0.0, max = 100.0, thresholds = SAMPLE_THRESHOLDS)

internal val SAMPLE_TRANSFORMATION = Transformation(id = "organize", options = JsonObject(emptyMap()))

internal fun samplePanel(
    content: PanelContent,
    options: FieldOptions = FieldOptions(),
    title: String = "Sample",
    overrides: List<FieldRules.Override> = emptyList(),
    transformations: List<Transformation> = emptyList(),
): Panel =
    Panel(
        key = PanelKey("1"),
        title = title,
        description = null,
        grid = GridPosition(x = 0, y = 0, width = 12, height = 8),
        targets = emptyList(),
        query = QueryOptions(maxDataPoints = null, minInterval = null, relativeTime = null, timeShift = null),
        fields = FieldRules(options, overrides),
        repeat = null,
        scope = VariableSelection(emptyMap()),
        transformations = transformations,
        content = content,
    )

internal fun sampleStat(
    colorMode: ColorMode = ColorMode.VALUE,
    orientation: Orientation = Orientation.AUTO,
    hasSparkline: Boolean = true,
): PanelContent.Stat =
    PanelContent.Stat(
        reduce = SAMPLE_REDUCE,
        orientation = orientation,
        textMode = TextMode.AUTO,
        colorMode = colorMode,
        hasSparkline = hasSparkline,
    )

internal fun sampleGauge(hasLabels: Boolean = false): PanelContent.Gauge =
    PanelContent.Gauge(
        reduce = SAMPLE_REDUCE,
        orientation = Orientation.AUTO,
        hasThresholdMarkers = true,
        hasThresholdLabels = hasLabels,
    )

internal fun sampleBarGauge(
    mode: DisplayMode,
    orientation: Orientation = Orientation.HORIZONTAL,
): PanelContent.BarGauge = PanelContent.BarGauge(reduce = SAMPLE_REDUCE, orientation = orientation, displayMode = mode)

internal val SAMPLE_TIMELINE =
    PanelContent.StateTimeline(
        isMergingEqualValues = true,
        valueVisibility = ValueVisibility.AUTO,
        legend = SAMPLE_LEGEND,
    )
