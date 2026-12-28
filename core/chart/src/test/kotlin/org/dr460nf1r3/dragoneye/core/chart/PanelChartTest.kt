package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.panel.OpenedPages
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelTile
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LOAD
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_REDUCE
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleBarGauge
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleField
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleGauge
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleSeries
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleStat
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Texts
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FlameGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GeomapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.HistogramContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.DisplayMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Text.Format
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Unsupported.Reason
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.RefusedRegex
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.TracesContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.TrendContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class PanelChartTest {
    @get:Rule
    val compose = createComposeRule()

    private val pages = OpenedPages()
    private val graph = PanelContent.TimeSeries(SAMPLE_LEGEND)

    @Test
    fun `a chart says its series with the last, lowest and highest value`() {
        show(samplePanel(graph, SAMPLE_LOAD, title = "CPU"), sampleData(sampleSeries("web", listOf(20.0, 90.0, 40.0))))

        compose
            .onNodeWithContentDescription("CPU. web: last 40%, minimum 20%, maximum 90%")
            .assertIsDisplayed()
    }

    @Test
    fun `a stat says the value that it shows`() {
        show(samplePanel(sampleStat(), title = "Up"), sampleData(sampleSeries("web", listOf(3.0))))

        compose.onNodeWithContentDescription("Up. web: 3").assertIsDisplayed()
    }

    @Test
    fun `each type with values has the ones of all series`() {
        val all = SAMPLE_REDUCE.copy(limit = 2)
        val types =
            listOf(
                sampleStat().copy(reduce = all),
                sampleGauge().copy(reduce = all),
                sampleBarGauge(DisplayMode.BASIC).copy(reduce = all),
                PieChartContent(all),
            )
        var content by mutableStateOf<PanelContent>(types.first())
        val data = sampleData(*Array(40) { sampleSeries("s$it", listOf(1.0)) })
        compose.setContent { DragonEyeTheme(isMotionRemoved = true) { PanelChart(samplePanel(content), data) } }

        types.forEach { type ->
            content = type
            compose.onNodeWithContentDescription("+30 more", substring = true).assertIsDisplayed()
        }
    }

    @Test
    fun `a value with a threshold says its state`() {
        show(samplePanel(sampleGauge(), SAMPLE_LOAD, title = "Disk"), sampleData(sampleSeries("web", listOf(95.0))))

        compose.onNodeWithContentDescription("Disk. web: 95%, state critical").assertIsDisplayed()
    }

    @Test
    fun `a state timeline says its states with their times`() {
        show(OUTAGE.panel, OUTAGE.data)

        compose
            .onNodeWithContentDescription("Jobs. backup: Up since 11:00. Before: Down from 10:00, Up from 09:00")
            .assertIsDisplayed()
    }

    @Test
    fun `a chart without data says so`() {
        show(samplePanel(graph, title = "CPU"), sampleData())

        compose.onNodeWithContentDescription("CPU. No data").assertIsDisplayed()
    }

    @Test
    fun `a list gives a chart its height`() {
        show(samplePanel(graph), sampleData(sampleSeries("web", listOf(1.0, 2.0))))

        compose.onNodeWithTag("panel").assertHeightIsEqualTo(200.dp)
    }

    @Test
    fun `a panel names a type that it cannot show`() {
        show(samplePanel(GeomapContent), sampleData())

        compose.onNodeWithText("geomap", substring = true).assertIsDisplayed()
    }

    @Test
    fun `each type without a drawing has a tile, in a list and in full screen`() {
        var content by mutableStateOf<PanelContent>(GeomapContent)
        compose.setContent { DragonEyeTheme(isMotionRemoved = true) { PanelChart(samplePanel(content), sampleData()) } }

        UNDRAWN.forEach { type ->
            content = type
            compose.onNodeWithText("Cannot show ${type.typeName}").assertIsDisplayed()
            assertFalse(type.typeName, type.isZoomable)
        }
    }

    @Test
    fun `a tile says why there is no drawing`() {
        var reason by mutableStateOf(Reason.EXTERNAL_PLUGIN)
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) { PanelTile(PanelContent.Unsupported("worldmap", reason)) }
        }
        val texts =
            mapOf(
                Reason.EXTERNAL_PLUGIN to "from a plugin",
                Reason.BROWSER_ONLY to "a live stream",
                Reason.NO_LIBRARY_PANEL to "a library panel",
                Reason.OLD_OPTIONS to "an old version of Grafana",
                Reason.UNKNOWN_CALCULATION to "this calculation",
                Reason.LOG_SOURCE to "the log lines of a Loki data source",
                Reason.NO_LOKI to "Choose a Loki data source",
            )

        Reason.entries.forEach { next ->
            reason = next
            compose.onNodeWithText(texts.getValue(next), substring = true).assertIsDisplayed()
        }
    }

    @Test
    fun `a failed query and a transformation have a notice`() {
        val data =
            sampleData(sampleSeries("web", listOf(1.0)))
                .copy(errors = mapOf("B" to "bad query"), unsupportedTransformations = listOf("spatial", "smoothing"))
        show(samplePanel(graph), data)

        compose.onNodeWithText("Query B failed: bad query").assertIsDisplayed()
        compose.onNodeWithText("the app does not have spatial, smoothing", substring = true).assertIsDisplayed()
    }

    @Test
    fun `an expression that the app does not use has a notice`() {
        val refused = listOf(RefusedRegex("/(/", isSlow = false), RefusedRegex("/(x+x+)+y/", isSlow = true))
        show(samplePanel(graph), sampleData(sampleSeries("web", listOf(1.0))).copy(refusedRegexes = refused))

        compose
            .onNodeWithText("/(/ has no effect, because the app cannot read it", substring = true)
            .assertIsDisplayed()
        compose.onNodeWithText("/(x+x+)+y/ has no effect, because it takes", substring = true).assertIsDisplayed()
    }

    @Test
    fun `an expression that is slow only for a part of a value has a notice`() {
        val slow = "/^(x+x+)+y/"
        val pills =
            FieldOptions(
                mappings = listOf(ValueMapping.Pattern(slow, ValueMapping.Display("found", null))),
                cell = CellStyle(look = CellStyle.Look.Pill),
            )
        val table = samplePanel(PanelContent.Table(hasHeader = true, sort = emptyList()), pills)
        show(table, sampleData(tableOf(refId = "A", text = "web, ${"x".repeat(100)}")))

        compose.onNodeWithText("$slow has no effect, because it takes", substring = true).assertIsDisplayed()
    }

    @Test
    fun `an expression that is slow only for the shown name has a notice`() {
        val slow = "/^(x+x+)+y/"
        val named =
            samplePanel(
                sampleStat().run { copy(reduce = reduce.copy(fields = slow)) },
                FieldOptions(displayName = "x".repeat(100)),
            )
        show(named, sampleData(sampleSeries("web", listOf(1.0))))

        compose.onNodeWithText("$slow has no effect, because it takes", substring = true).assertIsDisplayed()
    }

    @Test
    fun `a table with more than one result lets the user choose`() {
        val table = PanelContent.Table(hasHeader = true, sort = emptyList())
        show(samplePanel(table), sampleData(tableOf(refId = "A", text = "alpha"), tableOf(refId = "B", text = "beta")))

        compose.onNodeWithText("alpha").assertIsDisplayed()
        compose.onNodeWithText("B").performClick()

        compose.onNodeWithText("beta").assertIsDisplayed()
    }

    @Test
    fun `a text opens web pages but nothing else`() {
        showText("[page](https://example.org/a)")
        compose.onNodeWithText("page").performFirstLinkClick()

        assertEquals(listOf("https://example.org/a"), pages.addresses)
    }

    @Test
    fun `a text does not open other apps`() {
        showText("[page](intent://scan#Intent;scheme=zxing;end)")
        compose.onNodeWithText("page").performFirstLinkClick()

        assertEquals(emptyList<String>(), pages.addresses)
    }

    @Test
    fun `a script in a text is not visible`() {
        showText("Hello<script>alert(1)</script><style>p { color: red }</style>")

        compose.onNodeWithText("Hello").assertIsDisplayed()
    }

    private fun showText(content: String) = show(samplePanel(PanelContent.Text(Format.MARKDOWN, content)), sampleData())

    private fun show(
        panel: Panel,
        data: PanelData,
    ) {
        compose.setContent {
            pages.Around {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    PanelChart(panel = panel, data = data, modifier = Modifier.testTag("panel"), zone = ZoneOffset.UTC)
                }
            }
        }
    }

    private fun tableOf(
        refId: String,
        text: String,
    ) = Frame(refId = refId, name = null, fields = listOf(sampleField("name", Texts(listOf(text)))))

    private companion object {
        val UNDRAWN: List<PanelContent.Tile> =
            listOf(
                HeatmapContent,
                HistogramContent,
                StatusHistoryContent,
                TrendContent,
                XyChartContent,
                CandlestickContent,
                AlertListContent,
                DashboardListContent,
                AnnotationListContent,
                NewsContent,
                LogsTableContent,
                NodeGraphContent,
                GeomapContent,
                CanvasContent,
                FlameGraphContent,
                TracesContent,
            )
    }
}
