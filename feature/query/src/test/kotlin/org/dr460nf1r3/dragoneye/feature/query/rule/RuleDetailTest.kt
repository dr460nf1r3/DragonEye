package org.dr460nf1r3.dragoneye.feature.query.rule

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.feature.query.listing.LISTED_AT
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset
import org.junit.Rule as TestRule

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h860dp")
class RuleDetailTest {
    @get:TestRule
    val compose = createComposeRule()

    private var error: String? = null
    private var hosts by mutableStateOf(List(30) { "web-$it" })

    @Test
    fun `an alert stays in its place when one above it ends`() {
        show()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("DiskFull on web-20"))
        val before = compose.onNodeWithText("DiskFull on web-20").getUnclippedBoundsInRoot()

        hosts = hosts - "web-3"
        compose.waitForIdle()

        assertEquals(before, compose.onNodeWithText("DiskFull on web-20").getUnclippedBoundsInRoot())
    }

    @Test
    fun `two alerts with equal labels do not stop the app`() {
        hosts = listOf("web-1", "web-1")
        show()
    }

    @Test
    fun `the error of a rule has a title, and the user can select its text`() {
        error = "vector contains metrics with the same labelset"
        show()
        compose.onNodeWithText("Evaluation failed").assertIsDisplayed()

        compose.onNode(hasText(checkNotNull(error)), useUnmergedTree = true).performTouchInput { longClick(centerLeft) }

        compose.onAllNodes(isPopup()).onFirst().assertExists("The text has no handles of a selection")
    }

    private fun show() {
        compose.setContent {
            val rule =
                alerting("DiskFull", state = Rule.State.FIRING)
                    .run {
                        copy(
                            alerts = hosts.map { activeAlert("DiskFull", host = it) },
                            evaluation = evaluation.copy(lastError = error),
                        )
                    }
            val group = ruleGroup(name = "node", file = "/etc/prometheus/node.yml", rules = listOf(rule))
            Themed {
                RuleDetail(
                    item = RuleOverview.Item(id = "1", rule = rule, group = group),
                    time = ShownTime(LISTED_AT, ZoneOffset.UTC),
                    actions = RuleActions(),
                    onClose = {},
                )
            }
        }
        compose.waitForIdle()
    }
}
