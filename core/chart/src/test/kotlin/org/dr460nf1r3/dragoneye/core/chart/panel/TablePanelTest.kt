package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import org.dr460nf1r3.dragoneye.core.chart.PanelChart
import org.dr460nf1r3.dragoneye.core.chart.PanelScene
import org.dr460nf1r3.dragoneye.core.chart.PanelTouch
import org.dr460nf1r3.dragoneye.core.chart.WatchedList
import org.dr460nf1r3.dragoneye.core.chart.data.tableOf
import org.dr460nf1r3.dragoneye.core.chart.plot.assertDashboardScrolls
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleField
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.dashboard.fields.ROW_TABLES
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.DisplayMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.ValueMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Browser
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val CALCULATING = "Calculating the chart"
private const val COLUMNS = 1000
private const val FIRST_ROW = "Host: web-1, Used: 41"

@RunWith(RobolectricTestRunner::class)
class TablePanelTest {
    @get:Rule
    val compose = createComposeRule()

    private val followed = mutableListOf<ResolvedLink>()
    private val touch = PanelTouch(onPoint = {}, onLink = { followed += it })
    private val host = sampleField("Host", Column.Texts(listOf("web-1", "db-1")))
    private val used = sampleField("Used", Column.Numbers(listOf(41.0, 96.0)))

    @Test
    fun `a row says its values with their names`() {
        show(sceneOf(host, used), isLarge = false)

        compose.onNodeWithContentDescription(FIRST_ROW).assertIsDisplayed().assertHasNoClickAction()
    }

    @Test
    fun `a long row says how much is left`() {
        show(sceneOf(*columns(count = 12)), isLarge = false)

        val said = (1..10).joinToString { "c$it: v$it" }
        compose.onNodeWithContentDescription("$said, +2 more").assertExists()
    }

    @Test
    fun `a tap on a row in full screen shows its values and opens its link`() {
        val link = DataLink(title = "Disks of \${__value.text}", url = "https://x.example/\${__value.raw}")
        show(sceneOf(host, used, links = listOf(link)), isLarge = true)

        compose.onNodeWithContentDescription(FIRST_ROW).performClick()
        compose.onNodeWithText("Disks of web-1").performClick()

        assertEquals(listOf(Browser("https://x.example/web-1")), followed.map { it.target })
    }

    @Test
    fun `a link without a web address says why it does not open`() {
        val links = listOf(DataLink("Call", url = "tel:1"), DataLink("Runbook", url = "\${__data.fields.gone}"))
        show(sceneOf(host, used, links = links), isLarge = true)

        compose.onNodeWithContentDescription(FIRST_ROW).performClick()

        compose.onNodeWithText("Call").assertIsNotEnabled()
        compose.onNodeWithText("Cannot be opened, because this is not a web address: tel:1").assertIsDisplayed()
        compose.onNodeWithText("Runbook").assertIsNotEnabled()
        compose.onNodeWithText("Cannot be opened, because the address is empty").assertIsDisplayed()
    }

    @Test
    fun `a row with tables shows them in full screen`() {
        showDisks(hasHeader = true)

        compose.onNodeWithContentDescription("Disk: sda").assertIsDisplayed()
    }

    @Test
    fun `the table of a row has its header, also if the panel hides its own`() {
        showDisks(hasHeader = false)

        compose.onNodeWithText("Host", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Disk", useUnmergedTree = true).assertIsDisplayed()
    }

    private fun showDisks(hasHeader: Boolean) {
        val disks = Frame(refId = "A", name = null, fields = listOf(sampleField("Disk", Column.Texts(listOf("sda")))))
        val tables = sampleField(ROW_TABLES, Column.Nested(listOf(listOf(disks), listOf(disks))))
        show(sceneOf(host, used, tables, hasHeader = hasHeader), isLarge = true)

        compose.onNodeWithContentDescription(FIRST_ROW).performClick()
    }

    @Test
    fun `a table with many columns only draws the ones in view`() {
        show(sceneOf(*columns(count = COLUMNS)), isLarge = false)

        compose.onNodeWithText("c1").assertIsDisplayed()
        compose.onNodeWithText("c$COLUMNS").assertDoesNotExist()
        compose.onNodeWithText("c30").assertDoesNotExist()

        compose.onAllNodes(hasScrollAction()).onFirst().performSemanticsAction(SemanticsActions.ScrollBy) { scroll ->
            assertTrue(scroll(2000f, 0f))
        }

        compose.onNodeWithText("c30").assertExists()
        compose.onNodeWithText("c1").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w380dp-h700dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `a long text leaves the space for a column of bars`() {
        val names = List(3) { "node-$it.monitoring.europe-west.example.org" }
        val bars = FieldOptions(cell = CellStyle(look = Look.Gauge(DisplayMode.BASIC, ValueMode.TEXT)))
        val load = sampleField("Load", Column.Numbers(listOf(41.0, 74.0, 96.0))).copy(options = bars)
        show(sceneOf(sampleField("Host", Column.Texts(names)), used, load), isLarge = false)

        val header = compose.placeOf("Load")
        assertTrue("$header", header.left + 72.dp <= 380.dp)
        assertTrue(compose.placeOf("96").right <= 380.dp)
        assertTrue("${compose.placeOf(names.first())}", compose.placeOf(names.first()).width >= 72.dp)
    }

    @Test
    fun `the course of a cell is read once`() {
        var reads = 0
        val times = Column.Times(WatchedList(size = 100, onRead = { reads++ }) { it.toLong() })
        val course = tableOf("Time" to times, "Value" to Column.Numbers(List(100) { 1.0 })).copy(value = 7.0)

        show(sceneOf(sampleField("Trend", Column.Nested(listOf(listOf(course))))), isLarge = true)

        compose.onNodeWithContentDescription("Trend: 7").assertIsDisplayed()
        assertEquals(100, reads)
    }

    @Test
    fun `a dashboard scrolls from a table`() {
        compose.assertDashboardScrolls(sceneOf(host, used))
    }

    private fun columns(count: Int): Array<Field> =
        Array(count) { sampleField("c${it + 1}", Column.Texts(listOf("v${it + 1}"))) }

    private fun sceneOf(
        vararg fields: Field,
        links: List<DataLink> = emptyList(),
        hasHeader: Boolean = true,
    ): PanelScene {
        val rule = FieldRules.Override(FieldRules.Matcher.ByName("Host"), FieldOptions(links = links))
        val panel = samplePanel(PanelContent.Table(hasHeader = hasHeader, sort = emptyList()), overrides = listOf(rule))
        return PanelScene(panel, sampleData(Frame(refId = "A", name = null, fields = fields.toList())))
    }

    private fun show(
        scene: PanelScene,
        isLarge: Boolean,
    ) {
        compose.setContent {
            Themed { PanelChart(scene.panel, scene.data, touch = touch.takeIf { isLarge }) }
        }
        compose.waitFor("The table has no columns") {
            compose.onAllNodes(hasContentDescription(CALCULATING)).fetchSemanticsNodes().isEmpty()
        }
    }
}
