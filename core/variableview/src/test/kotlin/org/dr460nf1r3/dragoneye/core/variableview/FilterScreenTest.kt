package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher.Companion.keyNotDefined
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Suggestions
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.filterVariable
import org.dr460nf1r3.dragoneye.testing.screens.back
import org.dr460nf1r3.dragoneye.testing.screens.settle
import org.dr460nf1r3.dragoneye.testing.screens.tap
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val JOB = LabelFilter("job", Operator.EQUAL, listOf("node"))
private val ZONES = LabelFilter("zone", Operator.ONE_OF, listOf("a", "b", "c"))

private const val NOT_COMPLETE = "The list is not complete"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class FilterScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var bench: VariableBench

    @Test
    fun `a new filter asks for the label, the operator and the value`() {
        open(filterVariable(JOB))
        compose.tap("Add filter")
        compose.tap("zone")
        compose.tap("is not")
        compose.tap("b")

        assertEquals(listOf(JOB, LabelFilter("zone", Operator.NOT_EQUAL, listOf("b"))), filters())
        compose.onAllNodesWithText("zone").assertCountEquals(0)
    }

    @Test
    fun `an operator for several values applies them together`() {
        open(filterVariable())
        compose.tap("Add filter")
        compose.tap("zone")
        compose.tap("is one of")
        compose.onNodeWithText("Apply").assertIsNotEnabled()
        compose.tap("a")
        compose.tap("b")
        compose.tap("Apply")

        assertEquals(listOf(LabelFilter("zone", Operator.ONE_OF, listOf("a", "b"))), filters())
    }

    @Test
    fun `a tap on a filter changes its value at its place`() {
        open(filterVariable(JOB, ZONES))
        compose.onNodeWithText("zone = a, b +1").assertIsDisplayed()
        tapRow("job = node")
        compose.onNodeWithText("node").assertIsSelected()
        compose.tap("a")

        assertEquals(listOf(JOB.copy(values = listOf("a")), ZONES), filters())
    }

    @Test
    fun `a filter that limits nothing shows All`() {
        open(filterVariable(ZONES.copy(values = listOf("\$__all"))))

        row("zone = All").assertIsDisplayed()
    }

    @Test
    fun `another label needs new values`() {
        open(filterVariable(JOB))
        tapRow("job = node")
        compose.tap("job")
        compose.tap("zone")

        compose.onAllNodesWithText("node").assertCountEquals(0)
        compose.tap("a")
        assertEquals(listOf(LabelFilter("zone", Operator.EQUAL, listOf("a"))), filters())
    }

    @Test
    fun `back leads to the step before`() {
        open(filterVariable())
        compose.tap("Add filter")
        compose.tap("zone")
        compose.tap("is not")

        compose.back()
        compose.onNodeWithText("is one of").assertIsDisplayed()

        compose.back()
        compose.onNodeWithText("instance").assertIsDisplayed()
    }

    @Test
    fun `the cross and the button remove a filter`() {
        open(filterVariable(JOB, ZONES))
        compose.onNodeWithContentDescription("Remove the filter job = node").performClick()
        compose.settle()
        assertEquals(listOf(ZONES), filters())

        tapRow("zone = a, b +1")
        compose.tap("Remove filter")
        assertEquals(emptyList<LabelFilter>(), filters())
    }

    @Test
    fun `a failed question says why, and the user can try again`() {
        open(filterVariable())
        bench.editor.labels = Outcome.Failure(StackError.Unreachable)
        compose.tap("Add filter")
        compose.onNodeWithText("Server not reachable").assertIsDisplayed()

        bench.editor.labels = Outcome.Success(Suggestions(listOf("zone")))
        compose.tap("Try again")

        compose.onNodeWithText("zone").assertIsDisplayed()
    }

    @Test
    fun `each list says that a part of it is missing`() {
        open(filterVariable(hasGroups = true, groups = listOf("instance")))
        val part = Outcome.Success(Suggestions(listOf("instance", "zone"), isComplete = false))
        compose.tap("Add filter")
        compose.onNodeWithText(NOT_COMPLETE).assertDoesNotExist()
        compose.tap("zone")
        bench.editor.values = Outcome.Success(Suggestions(listOf("a"), isComplete = false))
        compose.tap("is")
        compose.onNodeWithText(NOT_COMPLETE).assertIsDisplayed()
        compose.tap("a")

        bench.editor.labels = part
        compose.tap("Group by")
        compose.onNodeWithText(NOT_COMPLETE).assertIsDisplayed()
        compose.tap("Apply")

        compose.tap("Add filter")
        compose.onNodeWithText(NOT_COMPLETE).assertIsDisplayed()
    }

    @Test
    fun `the user groups by several labels or by none`() {
        open(filterVariable(JOB, hasGroups = true, groups = listOf("zone")))
        compose.tap("Group by")
        compose.tap("instance")
        compose.tap("Apply")
        assertEquals(VariableValue.Filtered(listOf(JOB), listOf("zone", "instance")), value())

        compose.onNodeWithText("zone, instance").assertIsDisplayed()
        compose.tap("Group by")
        compose.tap("zone")
        compose.tap("instance")
        compose.tap("Apply")
        assertEquals(VariableValue.Filtered(listOf(JOB), emptyList()), value())
    }

    private fun open(variable: ResolvedVariable) {
        bench = VariableBench(variable)
        bench.editor.labels = Outcome.Success(Suggestions(listOf("instance", "zone")))
        bench.editor.values = Outcome.Success(Suggestions(listOf("a", "b")))
        bench.open(compose)
        compose.onNode(hasClickAction()).performClick()
        compose.settle()
    }

    // The button above the panels can have the same text, and it has a description.
    private fun row(text: String): SemanticsNodeInteraction =
        compose.onNode(hasText(text) and keyNotDefined(SemanticsProperties.ContentDescription))

    private fun tapRow(text: String) {
        row(text).performClick()
        compose.settle()
    }

    private fun value() = checkNotNull(bench.chosen("filters")) as VariableValue.Filtered

    private fun filters() = value().filters
}
