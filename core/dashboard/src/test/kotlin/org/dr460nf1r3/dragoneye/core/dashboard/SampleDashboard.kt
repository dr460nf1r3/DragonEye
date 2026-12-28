package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.Condition
import org.dr460nf1r3.dragoneye.core.dashboard.model.Conditions
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.FlameGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.LokiOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.QueryOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.RepeatLayout
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.TracesContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableTraits
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

private val OPTIONS = listOf(VariableOption(text = "Five", value = "5"))
private val CHOICE = Variable.Choice(isMulti = true, hasAll = true, allValue = ".*")
private val LEGEND = LegendOptions(true, isTable = false, calculations = listOf(Calculation.Standard.MAX))
private val REDUCE =
    ReduceOptions(
        calculation = Calculation.Standard.LAST_NOT_NULL,
        isShowingAllValues = false,
        limit = 5,
        fields = null,
    )
private val DISPLAY = ValueMapping.Display(text = "Down", color = "red")

private val FILTER = LabelFilter("job", LabelFilter.Operator.ONE_OF, values = listOf("a", "b"))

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
        Variable.Interval(
            name = "step",
            label = null,
            isHidden = false,
            saved = null,
            options = OPTIONS,
            automatic = Variable.Interval.Automatic(steps = 30, minimum = "10s"),
        ),
        Variable.Textbox(name = "note", label = null, isHidden = false, saved = VariableValue.Chosen(OPTIONS)),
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
        Variable.Switch(
            name = "lights",
            label = null,
            isHidden = false,
            saved = VariableValue.Chosen(OPTIONS),
            onValue = "5",
            offValue = "0",
            traits =
                VariableTraits(
                    description = "Help",
                    place = VariableTraits.Place.MENU,
                    isInLinks = false,
                    hasFreeInput = false,
                ),
        ),
        Variable.Filters(
            name = "filters",
            label = null,
            isHidden = false,
            saved = VariableValue.Filtered(listOf(FILTER), groups = listOf("job")),
            sourceUid = "prometheus",
            base = listOf(FILTER),
            labels = listOf("job"),
            hasGroups = true,
            oldGroupName = "by",
        ),
    )

/** The types that the app had before the filters. */
internal const val OLD_VARIABLES: Int = 7

private val MAPPINGS =
    listOf(
        ValueMapping.Exact("0", DISPLAY),
        ValueMapping.Range(from = null, to = 1.0, DISPLAY),
        ValueMapping.Pattern("dow.*", DISPLAY),
        ValueMapping.Special(ValueMapping.Special.Match.NULL_OR_NAN, DISPLAY),
    )

private val SAMPLE_CELLS =
    listOf(
        CellStyle.Look.Plain,
        CellStyle.Look.ColoredText,
        CellStyle.Look.ColoredBackground(isGradient = true, isWholeRow = true),
        CellStyle.Look.Gauge(PanelContent.BarGauge.DisplayMode.LCD, PanelContent.BarGauge.ValueMode.TEXT),
        CellStyle.Look.Pill,
        CellStyle.Look.Links,
        CellStyle.Look.Sparkline(isValueHidden = true),
    ).map { look ->
        CellStyle(
            look = look,
            alignment = CellStyle.Alignment.CENTER,
            width = 120,
            footer = listOf(Calculation.Standard.SUM, Calculation.Percentile(percent = 95)),
        )
    }

private val SCALES =
    listOf(
        GraphStyle.Axis.Scale.Linear,
        GraphStyle.Axis.Scale.Logarithmic(base = 10),
        GraphStyle.Axis.Scale.SymmetricLogarithmic(base = 2, linearThreshold = 0.5),
    )

private val STYLES =
    listOf(GraphStyle.Gaps.Open, GraphStyle.Gaps.Connected, GraphStyle.Gaps.ConnectedBelow(milliseconds = 60_000))
        .zip(SCALES) { gaps, scale ->
            GraphStyle(
                drawing = GraphStyle.Drawing.BARS,
                gaps = gaps,
                stacking = GraphStyle.Stacking(GraphStyle.Stacking.Mode.PERCENT, group = "A"),
                axis = GraphStyle.Axis(GraphStyle.Axis.Placement.RIGHT, scale = scale),
                transform = GraphStyle.Transform.NEGATIVE_Y,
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
        cell = SAMPLE_CELLS.last(),
        visibility = FieldVisibility(isHidden = true, isHiddenInLegend = false),
        links = listOf(DataLink(title = "Disk", url = "https://a.example/\${__value.raw}")),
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
            ).zip(STYLES + GraphStyle()).zip(SAMPLE_CELLS) { (matcher, style), cell ->
                FieldRules.Override(matcher, FieldOptions(graph = style, cell = cell))
            } + SAMPLE_CELLS.map { FieldRules.Override(FieldRules.Matcher.ByName("cell"), FieldOptions(cell = it)) },
    )

private val TRANSFORMATIONS =
    listOf(
        Transformation(
            id = "limit",
            options = buildJsonObject { put("limitField", JsonPrimitive(5)) },
            filter = buildJsonObject { put("id", JsonPrimitive("byRefId")) },
        ),
    )

private val CONDITIONS =
    Conditions(
        items =
            listOf(
                Condition.OnVariable("job", Condition.OnVariable.Comparison.MATCHES, value = "a.*"),
                Condition.OnData(isExpected = false),
                Condition.OnTimeRange(longest = "7d"),
            ),
        isEachNeeded = false,
        isShownWhenMet = true,
    )

internal val EACH_PANEL: List<Panel> =
    listOf(
        PanelContent.TimeSeries(LEGEND),
        PanelContent.Stat(
            reduce = REDUCE,
            orientation = Orientation.AUTO,
            textMode = PanelContent.TextMode.VALUE,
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
        PanelContent.Logs(hasTime = true),
        PanelContent.Unsupported("live", PanelContent.Unsupported.Reason.BROWSER_ONLY),
        PanelContent.Unsupported("logs", PanelContent.Unsupported.Reason.NO_LOKI),
        StatusHistoryContent(LEGEND, columnWidth = 0.5, rowsPerPage = 20),
        HeatmapContent(
            calculation = HeatmapContent.Calculation(time = HeatmapContent.Buckets("5m"), scale = Scale.Logarithmic(2)),
            colors = HeatmapContent.Colors(fill = "red", exponent = null),
        ),
        NewsContent("https://feed.example.org/news.xml"),
        DashboardListContent(tags = listOf("os"), folder = DashboardListContent.Folder.One("linux")),
        AlertListContent(
            states = setOf(AlertListContent.State.FIRING),
            groups = listOf("job"),
            origin = AlertListContent.Origin.Source(name = "Prometheus", uid = "p1"),
        ),
        NodeGraphContent(NodeGraphContent.Layout.GRID, arcColors = mapOf("arc__ok" to "green")),
        LogsTableContent,
        FlameGraphContent(),
        TracesContent,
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
            repeatLayout = RepeatLayout(isVertical = true, perRow = 3),
            timeZone = DashboardZone.Fixed("Asia/Tokyo"),
            scope = VariableSelection(mapOf("job" to VariableValue.Chosen(OPTIONS))),
            transformations = TRANSFORMATIONS,
            content = content,
            section = SectionKey("0"),
            conditions = CONDITIONS,
            links = listOf(DataLink(title = "Disk", url = "/d/disk")),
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
        loki = LokiOptions(maxLines = 40),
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
        ResolvedLink.Target.Refused("intent://scan"),
    ).map { ResolvedLink(title = "Disk", target = it) }
