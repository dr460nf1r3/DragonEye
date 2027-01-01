package org.dr460nf1r3.dragoneye.core.chart.panel

import android.os.Looper
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.PanelChart
import org.dr460nf1r3.dragoneye.core.chart.PanelTouch
import org.dr460nf1r3.dragoneye.core.chart.TableControl
import org.dr460nf1r3.dragoneye.core.chart.WatchedList
import org.dr460nf1r3.dragoneye.core.chart.rememberTableControl
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleField
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

private const val NOT_SORTED = "Not sorted"
private const val UPWARDS = "Sorted ascending"
private const val DOWNWARDS = "Sorted descending"
private const val MANY = 20_000
private val ROW = Regex("^Server: ([^,]*)")

/** What the user does with a table in full screen. The calculations run on another thread, as in the app. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class TableControlTest {
    @get:Rule
    val compose = createComposeRule()

    private val restoration = StateRestorationTester(compose)
    private val panel =
        samplePanel(
            PanelContent.Table(hasHeader = true, sort = emptyList()),
            FieldOptions(cell = CellStyle(isFilterable = true)),
        )
    private var data by mutableStateOf(tableOf(listOf("web-1", "db-1", "web-2"), listOf(9.0, 96.0, 81.0)))
    private lateinit var control: TableControl

    @Test
    fun `a tap on a title sorts upwards, then downwards, and then as the panel`() {
        show()
        assertServers("web-1", "db-1", "web-2")
        title(NOT_SORTED).performClick()
        assertServers("web-1", "web-2", "db-1")
        title(UPWARDS).performClick()
        assertServers("db-1", "web-2", "web-1")
        title(DOWNWARDS).performClick()
        assertServers("web-1", "db-1", "web-2")
        title(NOT_SORTED).assertIsDisplayed()
    }

    @Test
    fun `a screen reader can change the order`() {
        show()
        val title = title(NOT_SORTED).fetchSemanticsNode().config

        assertEquals("Change the order", title.getOrNull(SemanticsActions.OnClick)?.label)
        assertEquals(Role.Button, title.getOrNull(SemanticsProperties.Role))
    }

    @Test
    fun `the order and the filters stay after a refresh and a rotation`() {
        show()
        title(NOT_SORTED).performClick()
        filterBy("web-1", "web-2")
        assertServers("web-1", "web-2")

        data = tableOf(listOf("web-1", "db-1", "web-2", "web-1"), listOf(9.0, 96.0, 81.0, 99.0))
        assertServers("web-1", "web-2", "web-1")
        restoration.emulateSavedInstanceStateRestore()

        assertServers("web-1", "web-2", "web-1")
        compose.onNodeWithText("Server: 2 values").assertIsDisplayed()
        title(UPWARDS).assertIsDisplayed()
    }

    @Test
    fun `the sheet stays open after a rotation, and back leads to its first page`() {
        show()
        openFilter("Server")
        restoration.emulateSavedInstanceStateRestore()

        value("db-1").performClick()
        assertServers("db-1")
        compose.runOnIdle { control.goBack() }

        compose.onNodeWithText("Search in all columns").assertIsDisplayed()
        compose.onNode(hasText("Server") and hasText("db-1")).assertIsDisplayed()
    }

    @Test
    fun `a chip removes its filter`() {
        show()
        filterBy("db-1")
        compose.onNodeWithText("Server: db-1").performClick()

        assertServers("web-1", "db-1", "web-2")
        compose.onNodeWithContentDescription("Remove this filter").assertDoesNotExist()
    }

    @Test
    fun `a table without a match says so and removes the filters`() {
        show()
        compose.runOnIdle { control.openFilters() }
        compose.onNodeWithText("Search in all columns").performTextInput("mail")
        compose.runOnIdle { control.close() }
        compose.waitFor(hasText("No row matches the filters"))

        compose.onNodeWithText("Remove filters").performClick()

        assertServers("web-1", "db-1", "web-2")
        compose.onNodeWithText("Search: mail").assertDoesNotExist()
    }

    @Test
    fun `reset removes the search and each filter, and keeps the order`() {
        show()
        title(NOT_SORTED).performClick()
        filterBy("db-1")
        compose.runOnIdle { control.openFilters() }
        compose.onNodeWithText("Reset").performClick()

        assertServers("web-1", "web-2", "db-1")
    }

    @Test
    fun `a chosen value that a refresh removes can still be turned off`() {
        show()
        filterBy("db-1")
        data = tableOf(listOf("web-1"), listOf(9.0))
        compose.waitFor(hasText("No row matches the filters"))
        openFilter("Server")

        value("db-1").assertIsOn().performClick()
        value("web-1").assertIsOff()
        assertServers("web-1")
    }

    @Test
    fun `another result of the panel starts without the choices`() {
        val other = tableOf(listOf("mail"), listOf(1.0)).frames.single()
        data = data.copy(frames = data.frames + other.copy(refId = "B"))
        show()
        filterBy("db-1")

        compose.onNodeWithText("B").performClick()

        assertServers("mail")
        compose.onNodeWithText("Server: db-1").assertDoesNotExist()
    }

    @Test
    fun `a large table keeps its rows until the new order is there, and the screen does not wait`() {
        val ready = CountDownLatch(1)
        val isHeld = AtomicBoolean(false)
        val mainReads = AtomicInteger()
        val numbers =
            WatchedList(
                size = MANY,
                onRead = {
                    if (Looper.myLooper() == Looper.getMainLooper()) {
                        mainReads.incrementAndGet()
                    } else if (isHeld.get()) {
                        ready.await()
                    }
                },
                valueOf = { (MANY - it).toDouble() },
            )
        data = tableOf(List(MANY) { "host-$it" }, numbers)
        show()
        compose.waitFor(rowOf("host-0"))
        mainReads.set(0)
        isHeld.set(true)

        title(NOT_SORTED).performClick()
        compose.waitForIdle()

        compose.onNode(rowOf("host-0")).assertIsDisplayed()
        ready.countDown()
        compose.waitFor(rowOf("host-${MANY - 1}"))
        assertTrue("The main thread reads ${mainReads.get()} values", mainReads.get() < MANY / 10)
    }

    private fun title(state: String) = compose.onNode(hasText("Used") and hasStateDescription(state))

    private fun openFilter(column: String) {
        compose.runOnIdle { control.openFilters() }
        compose.onNode(hasText(column) and (hasText("All") or hasText("db-1"))).performClick()
    }

    private fun filterBy(vararg servers: String) {
        openFilter("Server")
        servers.forEach { value(it).performClick() }
        compose.runOnIdle { control.close() }
    }

    // The sheet calculates its values on another thread, so a row is not there at once.
    private fun value(server: String): SemanticsNodeInteraction {
        val row = hasText(server) and isToggleable()
        compose.waitFor(row)
        return compose.onNode(row)
    }

    private fun assertServers(vararg servers: String) {
        compose.waitFor("The table does not show ${servers.toList()}, but ${shownServers()}") {
            shownServers() == servers.toList()
        }
    }

    private fun shownServers(): List<String> =
        compose
            .onAllNodes(SemanticsMatcher("is a row") { node -> node.row() != null })
            .fetchSemanticsNodes()
            .sortedBy { it.positionInRoot.y }
            .mapNotNull { it.row() }

    private fun SemanticsNode.row(): String? =
        config
            .getOrNull(SemanticsProperties.ContentDescription)
            ?.firstNotNullOfOrNull { text -> ROW.find(text)?.run { groupValues.last() } }

    private fun rowOf(server: String) = SemanticsMatcher("row of $server") { it.row() == server }

    private fun tableOf(
        servers: List<String>,
        used: List<Double?>,
    ): PanelData =
        sampleData(
            Frame(
                refId = "A",
                name = null,
                fields =
                    listOf(
                        sampleField("Server", Column.Texts(servers)),
                        sampleField("Used", Column.Numbers(used)),
                    ),
            ),
        )

    private fun show() {
        restoration.setContent {
            CompositionLocalProvider(LocalInspectionMode provides false) {
                DragonEyeTheme(isMotionRemoved = true) {
                    control = rememberTableControl()
                    PanelChart(
                        panel = panel,
                        data = data,
                        modifier = Modifier.size(width = 380.dp, height = 700.dp),
                        touch = PanelTouch(onPoint = {}, onLink = {}, table = control),
                    )
                }
            }
        }
        compose.waitFor(hasText("Used") and hasStateDescription(NOT_SORTED))
    }
}
