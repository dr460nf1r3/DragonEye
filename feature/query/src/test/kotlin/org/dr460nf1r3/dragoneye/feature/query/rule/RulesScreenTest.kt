package org.dr460nf1r3.dragoneye.feature.query.rule

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.SavedStateHandle
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.feature.query.listing.answered
import org.dr460nf1r3.dragoneye.feature.query.listing.open
import org.dr460nf1r3.dragoneye.feature.query.navigation.RulesKey
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRuleSource
import org.dr460nf1r3.dragoneye.testing.fakes.MovedClock
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.feedConditions
import org.dr460nf1r3.dragoneye.testing.fakes.own
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.junit.Rule as TestRule

private const val DISK = "DiskFull"
private const val NODE = "NodeDown"
private const val CPU = "instance:cpu:rate5m"
private const val CONSOLE = "Open in console"
private const val ALERTS = "Show alerts"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class RulesScreenTest {
    @get:TestRule
    val compose = createComposeRule()

    private val restoration = StateRestorationTester(compose)
    private val firing = alerting(DISK, Rule.State.FIRING)
    private val source =
        FakeRuleSource().apply {
            groups +=
                ruleGroup(
                    name = "node",
                    file = "/rules/web.yml",
                    rules = listOf(firing, alerting(NODE), recording(CPU).failing()),
                )
            groups += ruleGroup(name = "node", file = "/rules/db.yml", rules = listOf(alerting(NODE)))
        }
    private val opened = mutableListOf<Any>()
    private lateinit var model: RulesViewModel

    @Test
    fun `a firing rule opens its alerts and its expression`() {
        show()
        compose.onNodeWithText(DISK).performClick()
        compose.onNodeWithText(ALERTS).performClick()
        compose.answered()
        compose.onNodeWithText(DISK).performClick()
        compose.onNodeWithText(CONSOLE).performClick()

        val matchers = mapOf("alertname" to DISK, "severity" to "critical", "team" to "infra")
        assertEquals(
            listOf(matchers.map { (name, value) -> LabelMatcher(name, value) }, ConsoleQuery(firing.expression)),
            opened,
        )
    }

    @Test
    fun `a rule that does not fire has no link to alerts`() {
        show(RulesKey(search = NODE))
        compose.onAllNodesWithText(NODE).onLast().performClick()

        compose.onNodeWithText(CONSOLE).assertIsDisplayed()
        compose.onAllNodesWithText(ALERTS).assertCountEquals(0)
    }

    @Test
    fun `the error of an evaluation is in the row and in the detail`() {
        show(RulesKey(health = Rule.Health.ERROR))
        compose.onNodeWithText("Failed 1").assertIsSelected()
        compose.onNodeWithText(DIVISION_ERROR).assertIsDisplayed()

        compose.onNodeWithText(CPU).performClick()
        compose.onAllNodesWithText(DIVISION_ERROR).assertCountEquals(2)
    }

    @Test
    fun `the detail has the evaluation and each alert of the rule`() {
        show()
        compose.onNodeWithText(DISK).performClick()
        listOf("/rules/web.yml", "1.2\u00a0ms", "5 min", "instance: web-1:9100", "Value: 3.2e-02").forEach { text ->
            compose
                .onAllNodes(hasScrollToNodeAction())
                .onLast()
                .performScrollToNode(hasText(text, substring = true))
        }
    }

    @Test
    fun `the search of the key is in the field, and the same rule of two files is there twice`() {
        show(RulesKey(search = NODE))

        compose.onNode(hasSetTextAction()).assertTextContains(NODE)
        compose.onNodeWithText("/rules/web.yml").assertIsDisplayed()
        compose.onNodeWithText("/rules/db.yml").assertIsDisplayed()
    }

    @Test
    fun `an open rule stays open when it leaves the filter, and after a restart`() {
        show()
        compose.onNodeWithText("Firing 1").performClick()
        compose.answered()
        compose.onNodeWithText(DISK).performClick()
        source.groups[0] = ruleGroup(name = "node", file = "/rules/web.yml", rules = listOf(alerting(DISK)))
        model.refresh()
        compose.answered()
        compose.onNodeWithText("No rule matches").assertExists()
        compose.onNodeWithText(CONSOLE).assertIsDisplayed()

        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText(CONSOLE).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w1200dp-h800dp")
    fun `a wide window shows the rule next to the list`() {
        show()
        compose.onNodeWithText("Choose a rule").assertIsDisplayed()
        compose.onNodeWithText(DISK).performClick()

        compose.onNodeWithText(CONSOLE).assertIsDisplayed()
        compose.onNodeWithText(CPU).assertIsDisplayed()
    }

    @Test
    fun `a group says when Prometheus evaluated it and how long that took`() {
        source.groups[1] = source.groups[1].copy(lastEvaluation = null)
        show()
        compose.onNodeWithText("Evaluated 9 seconds ago in 3\u00a0ms", substring = true).assertIsDisplayed()

        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("/rules/db.yml"))
        compose.onNode(hasText("/rules/db.yml") and hasText("Not evaluated")).assertIsDisplayed()
    }

    @Test
    fun `a stack without rules says so, and an error offers to try again`() {
        source.groups.clear()
        source.error = StackError.Unreachable
        show()
        source.error = null
        compose.onNodeWithText("Try again").performClick()
        compose.answered()

        compose.onNodeWithText("No rules").assertIsDisplayed()
    }

    private fun show(key: RulesKey = RulesKey()) {
        model =
            RulesViewModel(
                key = key,
                saved = SavedStateHandle(),
                own = FakeProfileStore(SAMPLE_PROFILE).own(),
                source = source,
                conditions = feedConditions(MovedClock()),
            )
        compose.open(restoration) {
            RulesRoute(
                key = key,
                viewModel = model,
                onBack = {},
                onSignIn = {},
                onOpenConsole = opened::add,
                onOpenAlerts = opened::add,
            )
        }
    }
}
