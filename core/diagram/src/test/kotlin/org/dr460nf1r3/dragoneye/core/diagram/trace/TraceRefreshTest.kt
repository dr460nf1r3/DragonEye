package org.dr460nf1r3.dragoneye.core.diagram.trace

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.TracesContent
import org.dr460nf1r3.dragoneye.core.diagram.RefreshedPanel
import org.dr460nf1r3.dragoneye.core.diagram.fieldOf
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class TraceRefreshTest {
    @get:Rule
    val compose = createComposeRule()

    private val panel = RefreshedPanel(compose, TracesContent)

    @Test
    fun `new data without a service never meets the rows of the old data`() {
        panel.show(trace("a" to "shop", "b" to "payment"))

        panel.refresh(trace("c" to "stock")) { panel.has("stock") }

        assertFalse(panel.has("payment"))
    }

    @Test
    fun `the details of a span close after the span has gone`() {
        panel.show(trace("a" to "shop", "b" to "payment"))
        panel.press("operation b")
        compose.onNodeWithText("Span ID").assertIsDisplayed()

        panel.refresh(trace("a" to "shop")) { panel.has("no longer in the data") }

        compose.onNodeWithText("“operation b” is no longer in the data.").assertIsDisplayed()
        compose.onNodeWithText("Span ID").assertDoesNotExist()
        panel.press("operation a")
        assertFalse(panel.has("no longer in the data"))
    }

    @Test
    fun `the details of a span show its new values`() {
        panel.show(trace("a" to "shop", "b" to "payment"))
        panel.press("operation b")

        panel.refresh(trace("a" to "shop", "x" to "stock", "b" to "payment", duration = 70)) { panel.has("70\u00a0ms") }

        compose.onNodeWithText("Span ID").assertIsDisplayed()
    }

    private fun trace(
        vararg spans: Pair<String, String>,
        duration: Int = 40,
    ) = Frame(
        refId = "A",
        name = "Trace",
        fields =
            listOf(
                fieldOf("traceID", spans.map { "t" }),
                fieldOf("spanID", spans.map { it.first }),
                fieldOf("parentSpanID", spans.map { "" }),
                fieldOf("serviceName", spans.map { it.second }),
                fieldOf("operationName", spans.map { "operation ${it.first}" }),
                fieldOf("startTime", *Array(spans.size) { 1_000 + it }),
                fieldOf("duration", *Array(spans.size) { duration }),
            ),
    )
}
