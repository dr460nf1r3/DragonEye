package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Unsupported.Reason
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.layout.LocalAssistant
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.dashboards.CPU_CHART
import org.dr460nf1r3.dragoneye.feature.dashboards.GAUGE
import org.dr460nf1r3.dragoneye.feature.dashboards.LAST_3_HOURS
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.PERCENT
import org.dr460nf1r3.dragoneye.feature.dashboards.PHONE_ON_ITS_SIDE
import org.dr460nf1r3.dragoneye.feature.dashboards.RANGE
import org.dr460nf1r3.dragoneye.feature.dashboards.STAT
import org.dr460nf1r3.dragoneye.feature.dashboards.TABLET
import org.dr460nf1r3.dragoneye.feature.dashboards.TIMELINE
import org.dr460nf1r3.dragoneye.feature.dashboards.UTC
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.data
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.ready
import org.dr460nf1r3.dragoneye.feature.dashboards.snapshot
import org.dr460nf1r3.dragoneye.testing.fakes.sampleLogFrame
import org.dr460nf1r3.dragoneye.testing.fakes.sampleLogs
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

/** A panel whose bar has all icons. */
internal val OPEN_PANEL =
    FullScreenPanelState.Content(
        panel = CPU_CHART.copy(description = "Busy time"),
        result = PanelResult(ready()),
        viewport = RANGE,
        isZoomed = false,
        isRangeApplicable = false,
        zone = UTC,
        snapshot = null,
        problem = null,
        time = DataTime(NOW),
        queries = listOf(PanelExpression(refId = "A", expression = "up", isGraph = true, window = LAST_3_HOURS)),
        logs = listOf(PanelLogs.Related(promql = "up", window = LAST_3_HOURS)),
    )

private val ZOOMED =
    OPEN_PANEL.copy(
        viewport = TimeRange(start = NOW - Duration.ofHours(1), end = NOW),
        isZoomed = true,
        isRangeApplicable = true,
    )

private val LINKS = listOf(DataLink(title = "Host", url = "/d/host"))

private val WITHOUT_DRAWING =
    OPEN_PANEL.copy(
        panel =
            panel(
                key = "map",
                title = "Sites",
                content = PanelContent.Unsupported("grafana-worldmap-panel", Reason.EXTERNAL_PLUGIN),
            ),
        queries = emptyList(),
        address = "https://stack.example/d/a?viewPanel=panel-4",
    )

private val STALE = ready() to StackError.Unreachable

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class FullScreenPanelScreenScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun phone() = screen("Panel_phone", OPEN_PANEL)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun darkAndZoomed() = screen("Panel_dark_zoomed", ZOOMED)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun zoomedGerman() = screen("Panel_german_zoomed", ZOOMED)

    @Test
    fun zoomedWithoutRange() = screen("Panel_zoomed_without_range", ZOOMED.copy(isRangeApplicable = false))

    @Test
    @Config(qualifiers = PHONE_ON_ITS_SIDE)
    fun onItsSide() = screen("Panel_on_its_side", ZOOMED)

    @Test
    @Config(qualifiers = TABLET)
    fun tablet() = screen("Panel_tablet", ZOOMED)

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = screen("Panel_large_font", ZOOMED)

    @Test
    fun value() {
        val stat = panel(key = "load", title = "Load", content = STAT, options = PERCENT)
        screen("Panel_value", OPEN_PANEL.copy(panel = stat))
    }

    @Test
    fun gauge() {
        val gauge = panel(key = "disk", title = "Disk", content = GAUGE, options = PERCENT)
        screen("Panel_gauge", OPEN_PANEL.copy(panel = gauge))
    }

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun timeline() {
        val options = PERCENT.copy(color = FieldColor(mode = "thresholds", fixed = null))
        val states = panel(key = "cpu", title = "CPU load", content = TIMELINE, options = options)
        val frames =
            listOf("web-1" to 60.0, "web-2" to 85.0, "db-1" to 20.0).flatMap { (name, middle) ->
                ready(name, middle).data.frames
            }
        val answer = ready().copy(data = PanelData(frames, errors = emptyMap()))
        screen("Panel_timeline", OPEN_PANEL.copy(panel = states, result = PanelResult(answer)))
    }

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun logs() = screen("Panel_logs", linesOf("A"))

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun logsMenu() = openMenu(name = "Panel_logs_menu", button = "More")

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun logsMenuGerman() = openMenu(name = "Panel_logs_menu_german", button = "Mehr")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun withAssistant() = assisted("Panel_assistant")

    @Test
    @Config(qualifiers = PHONE_DARK, fontScale = 2f)
    fun withAssistantAndLargestFont() = assisted("Panel_assistant_large_font")

    private fun assisted(name: String) =
        picture(name) {
            CompositionLocalProvider(LocalAssistant provides {}) {
                AtTime(NOW) { FullScreenPanelScreen(OPEN_PANEL, onAction = {}) }
            }
        }

    @Test
    fun severalValues() {
        val stat = panel(key = "load", title = "Load", content = STAT, options = PERCENT)
        val frames = listOf("node-1", "node-2", "node-3").flatMap { ready(it, middle = 80.0).data.frames }
        val answer = ready().copy(data = PanelData(frames, errors = emptyMap()))
        screen("Panel_several_values", OPEN_PANEL.copy(panel = stat, result = PanelResult(answer)))
    }

    @Test
    fun staleData() {
        val (answer, error) = STALE
        val result = PanelResult(answer, error)
        val time = DataTime(NOW, isOutdated = true)
        screen("Panel_stale", OPEN_PANEL.copy(result = result, problem = error, time = time))
    }

    @Test
    fun snapshot() {
        val saved = snapshot(dashboard(), panels = mapOf(CPU_CHART.key to data()))
        val time = DataTime(NOW - Duration.ofDays(1), isOutdated = true)
        screen("Panel_snapshot", OPEN_PANEL.copy(snapshot = saved, time = time, problem = StackError.Unreachable))
    }

    @Test
    fun links() = screen("Panel_links", linked())

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun linksGerman() = screen("Panel_links_german", linked())

    @Test
    fun linkedValues() {
        val stat = panel(key = "load", title = "Load", content = STAT, options = PERCENT.copy(links = LINKS))
        val frames = listOf("node-1", "node-2").flatMap { ready(it, middle = 80.0).data.frames }
        val answer = ready().copy(data = PanelData(frames, errors = emptyMap()))
        screen("Panel_linked_values", OPEN_PANEL.copy(panel = stat, result = PanelResult(answer)))
    }

    // The chart has a link for its values and the panel has one of its own. A filter is missing in the query.
    private fun linked(): FullScreenPanelState.Content {
        val chart = CPU_CHART.copy(fields = CPU_CHART.fields.copy(defaults = PERCENT.copy(links = LINKS)))
        return OPEN_PANEL.copy(
            panel = chart,
            result = PanelResult(ready().copy(unfiltered = listOf("A"))),
            links = listOf(ResolvedLink("Runbook", ResolvedLink.Target.Browser("https://docs.example/runbook"))),
        )
    }

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun transformations() {
        val load = FieldOptions(unit = "percent", min = 0.0, max = 100.0)
        val background =
            load.copy(
                cell = CellStyle(look = CellStyle.Look.ColoredBackground()),
                color = FieldColor("continuous-GrYlRd", fixed = null),
            )
        val table =
            panel(
                key = "places",
                title = "Load of each site",
                content = PanelContent.Table(hasHeader = true, sort = emptyList()),
            )
        val fields =
            listOf(
                Field(
                    name = "Site",
                    labels = emptyMap(),
                    displayName = null,
                    column = Column.Texts(listOf("Berlin", "Madrid", "Oslo", "Paris")),
                ),
                Field(
                    name = "Load",
                    labels = emptyMap(),
                    displayName = null,
                    column = Column.Numbers(listOf(12.0, 48.0, 71.0, 96.0)),
                    options = background,
                ),
            )
        val data =
            PanelData(
                frames = listOf(Frame(refId = "A", name = null, fields = fields)),
                errors = emptyMap(),
                unsupportedTransformations = listOf("spatial"),
            )
        val answer = PanelResult(ready().copy(data = data))
        screen("Panel_transformations", OPEN_PANEL.copy(panel = table, result = answer))
    }

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun logsTable() {
        val table = panel(key = "logs", title = "Grafana log", content = LogsTableContent())
        val lines = PanelResult(PanelState.Ready(sampleLogFrame(RANGE.end), RANGE, NOW))
        screen("Panel_logs_table", OPEN_PANEL.copy(panel = table, result = lines, queries = emptyList()))
    }

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun withoutDrawing() = screen("Panel_without_drawing", WITHOUT_DRAWING)

    @Test
    @Config(qualifiers = PHONE_ON_ITS_SIDE, fontScale = 2f)
    fun withoutDrawingAndLittleSpace() = screen("Panel_without_drawing_large_font", WITHOUT_DRAWING)

    @Test
    fun missing() = screen("Panel_missing", FullScreenPanelState.Failed(StackError.NotFound))

    private fun linesOf(vararg queries: String): FullScreenPanelState.Content {
        val lines = PanelResult(PanelState.Ready(sampleLogs(RANGE.end), RANGE, NOW))
        val logs = panel(key = "logs", title = "Grafana log", content = PanelContent.Logs(hasTime = true))
        val links =
            queries.map {
                PanelLogs.Lines(refId = it, expression = "{job=\"grafana\"}", source = "loki", window = LAST_3_HOURS)
            }
        return OPEN_PANEL.copy(panel = logs, result = lines, queries = emptyList(), logs = links)
    }

    private fun openMenu(
        name: String,
        button: String,
    ) {
        compose.setContent { Themed { AtTime(NOW) { FullScreenPanelScreen(linesOf("A", "B"), onAction = {}) } } }
        compose.onNodeWithContentDescription(button).performSemanticsAction(SemanticsActions.OnClick)
        compose.windowPicture(name)
    }

    private fun screen(
        name: String,
        state: FullScreenPanelState,
    ) = picture(name) { AtTime(NOW) { FullScreenPanelScreen(state, onAction = {}) } }
}
