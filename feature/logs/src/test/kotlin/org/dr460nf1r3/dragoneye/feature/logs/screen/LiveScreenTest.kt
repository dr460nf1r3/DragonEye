package org.dr460nf1r3.dragoneye.feature.logs.screen

import android.content.Intent
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import org.dr460nf1r3.dragoneye.core.logs.TailEnd
import org.dr460nf1r3.dragoneye.core.ui.address.AddressHost
import org.dr460nf1r3.dragoneye.core.ui.address.DocumentationPage
import org.dr460nf1r3.dragoneye.feature.logs.LOGS_NOW
import org.dr460nf1r3.dragoneye.feature.logs.LogsEnvironment
import org.dr460nf1r3.dragoneye.feature.logs.NODE
import org.dr460nf1r3.dragoneye.feature.logs.lineBefore
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogSearch
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsKey
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsLinks
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp")
class LiveScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val environment = LogsEnvironment(lines = 40)
    private var received = 0

    @Test
    fun `a new line is visible at the newest place, and a stop keeps it`() {
        show()
        text("Live").performClick()
        compose.waitFor(hasContentDescription("no new lines"))
        receive()

        compose.waitFor(hasText("new 1"))
        text("new 1").assertIsDisplayed()
        text("Stop").performClick()
        compose.waitFor(hasText("Run"))
        text("new 1").assertIsDisplayed()
        assertEquals(0, environment.source.tails.openCount)
    }

    @Test
    fun `a new line comes into view while the first line is at the top`() {
        show()
        text("Live").performClick()
        compose.waitFor(hasText("Stop"))
        list().performScrollToIndexOfFirstLine()
        receive()
        compose.waitFor(hasText("new 1"))
        receive()
        compose.waitFor(hasText("new 2"))

        text("new 2").assertIsDisplayed()
    }

    @Test
    fun `lines wait while the user reads an older one, and the button leads to them`() {
        show()
        text("Live").performClick()
        compose.waitFor(hasText("Stop"))
        list().performScrollToNode(hasText("line 30", substring = true))
        compose.waitForIdle()
        receive()
        receive()

        compose.waitFor(hasText("2 new lines"))
        text("line 30").assertIsDisplayed()
        text("2 new lines").performClick()

        compose.waitFor(hasText("new 2"))
        text("new 2").assertIsDisplayed()
        text("2 new lines").assertDoesNotExist()
    }

    @Test
    fun `lines wait while a line is open`() {
        show()
        text("Live").performClick()
        compose.waitFor(hasText("Stop"))
        text("line 1\"").performClick()
        compose.waitForIdle()
        receive()

        compose.waitFor(hasText("1 new line"))
    }

    @Test
    fun `a query for numbers cannot be live`() {
        show()
        text("Live").assertIsEnabled()
        text("Code").performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("rate($NODE[5m])")

        text("Live").assertIsNotEnabled()
        text("Run").assertIsEnabled()
    }

    @Test
    fun `the screen stays on only during the tail`() {
        show()
        assertEquals(false, isKeptOn())
        text("Live").performClick()
        compose.waitFor(hasText("Stop"))
        assertEquals(true, isKeptOn())
        text("Stop").performClick()
        compose.waitFor(hasText("Run"))
        assertEquals(false, isKeptOn())
    }

    @Test
    fun `a proxy without WebSockets leads to the documentation`() {
        environment.source.tails.refusal = TailEnd.NoWebSocket
        show()
        text("Live").performClick()
        compose.waitFor(hasText("Open the documentation"))
        text("Open the documentation").performClick()
        compose.waitForIdle()

        val started = shadowOf(compose.activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW to DocumentationPage.LIVE_LOGS.page, started.action to started.dataString)
    }

    @Test
    fun `the user can try again after too many tails`() {
        environment.source.tails.refusal = TailEnd.TooManyTails
        show()
        text("Live").performClick()
        compose.waitFor(hasText("Too many live tails"))
        environment.source.tails.refusal = null
        compose.onNodeWithText("Try again").performClick()

        compose.waitFor(hasText("Stop"))
        text("Too many live tails").assertDoesNotExist()
    }

    private fun text(part: String): SemanticsNodeInteraction = compose.onNodeWithText(part, substring = true)

    private fun list() = compose.onNode(hasScrollToNodeAction())

    // The editor is above the lines.
    private fun SemanticsNodeInteraction.performScrollToIndexOfFirstLine() = performScrollToIndex(1)

    private fun receive() {
        received++
        val line = lineBefore(minutes = 0).copy(time = LOGS_NOW.plusSeconds(received.toLong()), text = "new $received")
        compose.runOnIdle { environment.source.receive(line) }
    }

    private fun isKeptOn(): Boolean =
        compose.runOnIdle {
            compose.activity.window.decorView
                .withChildren()
                .any { it.keepScreenOn }
        }

    private fun View.withChildren(): List<View> {
        val group = this as? ViewGroup
        return listOf(this) + group?.run { (0 until childCount).flatMap { getChildAt(it).withChildren() } }.orEmpty()
    }

    private fun show() {
        val link = LogSearch(NODE)
        val model = environment.open(link)
        compose.setContent {
            Themed {
                AddressHost(onOpenInApp = { false }) {
                    LogsRoute(
                        key = LogsKey(link),
                        onBack = {},
                        links = LogsLinks(),
                        isSignedOut = false,
                        viewModel = model,
                    )
                }
            }
        }
        compose.waitForIdle()
    }
}
