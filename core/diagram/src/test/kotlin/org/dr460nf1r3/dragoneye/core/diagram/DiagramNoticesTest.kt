package org.dr460nf1r3.dragoneye.core.diagram

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.RefusedRegex
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneOffset

private const val EXPRESSION = "(web"
private const val NOTICE = "The regular expression $EXPRESSION has no effect, because the app cannot read it"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
class DiagramNoticesTest {
    @get:Rule
    val compose = createComposeRule()

    private val display = ValueMapping.Display(text = "Mapped", color = null)
    private val panel =
        panelOf(NodeGraphContent(), FieldOptions(mappings = listOf(ValueMapping.Pattern(EXPRESSION, display))))
    private val nodes = Frame(refId = "A", name = null, fields = listOf(fieldOf("id", listOf("web", "shop"))))
    private val data = dataOf(nodes).copy(refusedRegexes = listOf(RefusedRegex(EXPRESSION, isSlow = false)))

    @Test
    fun `a dashboard says that a mapping has no effect`() =
        assertNotice(NOTICE) { Column(Modifier.size(360.dp)) { PanelDiagram(inputOf(data)) } }

    @Test
    fun `full screen says that a mapping has no effect`() = assertNotice(NOTICE) { LargePanelDiagram(inputOf(data)) }

    @Test
    fun `a diagram says that a transformation is missing`() =
        assertNotice("Shows the data without its transformations, because the app does not have spatial") {
            LargePanelDiagram(inputOf(dataOf(nodes).copy(unsupportedTransformations = listOf("spatial"))))
        }

    private fun inputOf(data: PanelData) =
        DiagramInput(panel = panel, data = data, zone = ZoneOffset.UTC, files = SampleFiles())

    private fun assertNotice(
        text: String,
        content: @Composable () -> Unit,
    ) {
        compose.setContent { Themed { content() } }
        compose.waitUntil {
            compose.onAllNodes(hasContentDescription("Calculating the chart")).fetchSemanticsNodes().isEmpty()
        }

        compose.onNodeWithText(text).assertIsDisplayed()
    }
}
