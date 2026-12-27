package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.QueryOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

private val OPTIONS = listOf(VariableOption(text = "Five", value = "5"))
private val CHOICE = Variable.Choice(isMulti = true, hasAll = true, allValue = ".*")
private val LEGEND = LegendOptions(true, isTable = false, calculations = listOf(ReduceOptions.Calculation.MAX))
private val REDUCE =
    ReduceOptions(
        calculation = ReduceOptions.Calculation.LAST_NOT_NULL,
        isShowingAllValues = false,
        limit = 5,
        fields = null,
    )
private val DISPLAY = ValueMapping.Display(text = "Down", color = "red")

internal val EACH_VARIABLE: List<Variable> =
    listOf(
        Variable.Query(
            name = "job",
            label = "Job",
            isHidden = false,
            saved = VariableValue.All,
            sourceUid = "prometheus",
            query = "label_values(up, job)",
            regex = "/node.*/",
            sort = Variable.Sort(Variable.Sort.Order.NATURAL, isDescending = true),
            hasTimeRefresh = true,
            choice = CHOICE,
        ),
        Variable.Custom(
            name = "top",
            label = null,
            isHidden = false,
            saved = VariableValue.Chosen(OPTIONS),
            options = OPTIONS,
            choice = CHOICE,
        ),
        Variable.Constant(name = "env", label = null, isHidden = true, saved = VariableValue.Chosen(OPTIONS)),
        Variable.Interval(name = "step", label = null, isHidden = false, saved = null, options = OPTIONS),
        Variable.DataSource(
            name = "source",
            label = null,
            isHidden = false,
            saved = null,
            sourceType = "prometheus",
            regex = null,
            choice = CHOICE,
        ),
        Variable.Unsupported(name = "filter", label = null, isHidden = false, saved = null, typeName = "adhoc"),
    )

private val MAPPINGS =
    listOf(
        ValueMapping.Exact("0", DISPLAY),
        ValueMapping.Range(from = null, to = 1.0, DISPLAY),
        ValueMapping.Pattern("dow.*", DISPLAY),
        ValueMapping.Special(ValueMapping.Special.Match.NULL_OR_NAN, DISPLAY),
    )

private val STYLES =
    listOf(GraphStyle.Gaps.Open, GraphStyle.Gaps.Connected, GraphStyle.Gaps.ConnectedBelow(milliseconds = 60_000))
        .map { gaps ->
            GraphStyle(
                drawing = GraphStyle.Drawing.BARS,
                gaps = gaps,
                stacking = GraphStyle.Stacking(GraphStyle.Stacking.Mode.PERCENT, group = "A"),
                axis = GraphStyle.Axis(GraphStyle.Axis.Placement.RIGHT, logarithmBase = 10),
            )
        }

private val OPTIONS_OF_FIELDS =
    FieldOptions(
        unit = "percent",
        thresholds =
            Thresholds(
                Thresholds.Mode.ABSOLUTE,
                listOf(Thresholds.Step(start = null, "green"), Thresholds.Step(start = 90.0, "red")),
            ),
        mappings = MAPPINGS,
        color = FieldColor(mode = "thresholds", fixed = null),
        cell = CellStyle(isHidden = true, CellStyle.Coloring.TEXT),
    )

private val RULES =
    FieldRules(
        defaults = OPTIONS_OF_FIELDS,
        overrides =
            listOf(
                FieldRules.Matcher.ByName("Value"),
                FieldRules.Matcher.ByRegexp("/load.*/"),
                FieldRules.Matcher.ByType(FieldRules.ColumnType.TIME),
                FieldRules.Matcher.ByFrameRefId("A"),
            ).zip(STYLES + GraphStyle()) { matcher, style ->
                FieldRules.Override(matcher, FieldOptions(graph = style))
            },
    )

internal val EACH_PANEL: List<Panel> =
    listOf(
        PanelContent.TimeSeries(LEGEND),
        PanelContent.Stat(
            reduce = REDUCE,
            orientation = Orientation.AUTO,
            textMode = PanelContent.Stat.TextMode.VALUE,
            colorMode = PanelContent.Stat.ColorMode.BACKGROUND,
            hasSparkline = true,
        ),
        PanelContent.Gauge(
            reduce = REDUCE,
            orientation = Orientation.AUTO,
            hasThresholdMarkers = true,
            hasThresholdLabels = false,
        ),
        PanelContent.BarGauge(REDUCE, Orientation.HORIZONTAL, PanelContent.BarGauge.DisplayMode.LCD),
        PanelContent.Table(hasHeader = true, listOf(PanelContent.Table.Sort("Value", isDescending = true))),
        PanelContent.Text(PanelContent.Text.Format.MARKDOWN, "# Title"),
        PanelContent.StateTimeline(true, PanelContent.StateTimeline.ValueVisibility.AUTO, LEGEND),
        PanelContent.Unsupported("geomap"),
    ).mapIndexed { index, content ->
        Panel(
            key = PanelKey("$index"),
            title = "Panel $index",
            description = null,
            grid = GridPosition(x = 0, y = index, width = 24, height = 8),
            targets = listOf(sampleTarget()),
            query = QueryOptions(maxDataPoints = 100, minInterval = "10s", relativeTime = null, timeShift = "1d"),
            fields = RULES,
            repeat = "job",
            scope = VariableSelection(mapOf("job" to VariableValue.Chosen(OPTIONS))),
            hasTransformations = false,
            content = content,
        )
    }

private fun sampleTarget() =
    Target(
        refId = "A",
        sourceUid = "prometheus",
        expression = "up",
        legend = "{{job}}",
        isInstant = false,
        isRange = true,
        format = "time_series",
        minStep = null,
        model = buildJsonObject { put("expr", JsonPrimitive("up")) },
    )

internal val LINKS: List<DashboardLink> =
    listOf(DashboardLink.Target.Address("/d/disk"), DashboardLink.Target.Tagged(listOf("os"))).map { target ->
        DashboardLink(title = "Disk", target = target, hasTime = true, hasVariables = false)
    }

private val LINK_START =
    DashboardStart(
        LAST_HOUR,
        VariableSelection(mapOf("job" to VariableValue.All, "top" to VariableValue.Chosen(OPTIONS))),
    )

internal val RESOLVED_LINKS: List<ResolvedLink> =
    listOf(
        ResolvedLink.Target.Browser("https://docs.example/"),
        ResolvedLink.Target.OneDashboard("disk", LINK_START),
        ResolvedLink.Target.Dashboards(listOf("os"), LINK_START),
    ).map { ResolvedLink(title = "Disk", target = it) }
