package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableProblem
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableTraits
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.dr460nf1r3.dragoneye.testing.fakes.option
import org.dr460nf1r3.dragoneye.testing.fakes.queryVariable
import org.dr460nf1r3.dragoneye.testing.fakes.switchVariable
import org.dr460nf1r3.dragoneye.testing.screens.back
import org.dr460nf1r3.dragoneye.testing.screens.settle
import org.dr460nf1r3.dragoneye.testing.screens.tap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class VariableScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var bench: VariableBench
    private val severalJobs = customVariable("job", listOf("node", "mysql", "redis"), isMulti = true)

    @Test
    fun `several values apply together`() {
        openSheet(severalJobs)
        compose.onNodeWithText("1 selected").assertIsDisplayed()
        compose.tap("node")
        compose.onNodeWithText("Apply").assertIsNotEnabled()
        compose.tap("mysql")
        compose.tap("redis")
        compose.onNodeWithText("Apply").assertIsEnabled()
        compose.tap("Apply")

        assertEquals(VariableValue.Chosen(severalJobs.options.drop(1)), kept())
        compose.onAllNodesWithText("Apply").assertCountEquals(0)
    }

    @Test
    fun `all values and one value exclude each other`() {
        openSheet(severalJobs)
        compose.tap("All")
        compose.onNodeWithText("All values are selected").assertIsDisplayed()
        compose.tap("Apply")

        assertEquals(VariableValue.All, kept())
    }

    @Test
    fun `the user types the value of a text box`() {
        val job = Variable.Textbox(name = "job", label = null, isHidden = false, saved = null)
        openSheet(ResolvedVariable(job, emptyList(), VariableValue.Chosen(listOf(option("node")))))
        compose.onNode(hasSetTextAction()).performTextReplacement("api")
        compose.tap("Apply")

        assertEquals(VariableValue.Chosen(listOf(option("api"))), kept())
    }

    @Test
    fun `a text box can be empty`() {
        val note = Variable.Textbox(name = "note", label = null, isHidden = false, saved = null)
        open(ResolvedVariable(note, emptyList(), VariableValue.Chosen(listOf(option("")))))

        compose.onNodeWithText("note: None").assertIsDisplayed()
    }

    @Test
    fun `a switch changes with one tap`() {
        open(switchVariable("debug", isOn = true))

        compose.onNodeWithText("debug").assertIsSelected().performClick()
        compose.settle()

        assertEquals(VariableValue.Chosen(listOf(option("0"))), kept("debug"))
    }

    @Test
    fun `the user can use a value that is not in the list`() {
        openSheet(customVariable("job", listOf("node", "mysql")))
        compose.tap("Other value")
        compose.onNode(hasSetTextAction()).performTextInput("post")
        compose.settle()
        compose.tap("Use “post”")

        assertEquals(VariableValue.Chosen(listOf(option("post"))), kept())
    }

    @Test
    fun `the data source finds the options for the text of the user`() {
        openSheet(searchedVariable("job"))
        bench.editor.options = { text -> Outcome.Success(listOf(option("$text-7"))) }
        compose.onNode(hasSetTextAction()).performTextInput("web")
        compose.settle()
        compose.mainClock.advanceTimeBy(400)
        compose.settle()
        compose.tap("web-7")

        assertEquals(listOf("web"), bench.editor.questions.map { it.second })
        assertEquals(VariableValue.Chosen(listOf(option("web-7"))), kept())
    }

    @Test
    fun `a variable without its options says why, and the user can try again`() {
        val failed = VariableProblem.Failed(StackError.Unreachable)
        openSheet(customVariable("job", listOf("node")).copy(problem = failed), "The values did not load")
        compose.onNodeWithText("Server not reachable").assertIsDisplayed()
        compose.tap("Try again")

        assertEquals(1, bench.retries)
    }

    @Test
    fun `a data source of another type cannot give the values`() {
        openSheet(customVariable("job", listOf("node")).copy(problem = VariableProblem.OtherSource("mysql")))

        compose.onNodeWithText("mysql", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the row says which variable still loads`() {
        open(customVariable("job", listOf("node")).copy(isLoading = true))

        compose.onNode(hasStateDescription("Loading")).assertIsDisplayed()
    }

    @Test
    fun `the user can change several variables of the list`() {
        openFirstOfList()
        compose.tap("b1")
        compose.tap("v2")
        compose.tap("b2")

        assertEquals(VariableValue.Chosen(listOf(option("b1"))), kept("v1"))
        assertEquals(VariableValue.Chosen(listOf(option("b2"))), kept("v2"))
        compose.tap("Reset")
        assertNull(kept("v1"))
        compose.onAllNodesWithText("Reset").assertCountEquals(0)
    }

    @Test
    fun `back leads from a variable to the list and then to the dashboard`() {
        openFirstOfList()
        compose.onNodeWithText("b1").assertIsDisplayed()

        compose.back()
        compose.onAllNodesWithText("b1").assertCountEquals(0)
        compose.onNodeWithText("v4").assertExists()

        compose.back()
        compose.onAllNodesWithText("v4").assertCountEquals(0)
    }

    @Test
    fun `the variables of the menu are behind the last chip`() {
        val job = customVariable("job", listOf("node"))
        val inMenu = VariableTraits(place = VariableTraits.Place.MENU)
        open(job.copy(variable = (job.variable as Variable.Custom).copy(traits = inMenu)))

        compose.onAllNodesWithText("job", substring = true).assertCountEquals(0)
        compose.tap("More variables")
        compose.onNodeWithText("job").assertIsDisplayed()
    }

    @Test
    fun `a chip without its label still says it to a reader of the screen`() {
        val job = customVariable("job", listOf("node"))
        val short = VariableTraits(place = VariableTraits.Place.CHIP_WITHOUT_LABEL)
        open(job.copy(variable = (job.variable as Variable.Custom).copy(traits = short)))

        compose.onNodeWithText("node").assertIsDisplayed()
        compose.onNodeWithContentDescription("job: node").assertIsDisplayed()
    }

    private fun openFirstOfList() {
        val many = List(5) { customVariable("v$it", listOf("a$it", "b$it")) }
        open(*many.toTypedArray())
        compose.tap("All variables")
        compose.tap("v1")
    }

    private fun openSheet(
        variable: ResolvedVariable,
        state: String? = null,
    ) {
        open(variable)
        if (state != null) compose.onNode(hasStateDescription(state)).assertIsDisplayed()
        compose.tap("job: node")
    }

    private fun open(vararg variables: ResolvedVariable) {
        bench = VariableBench(*variables)
        bench.open(compose)
    }

    private fun kept(name: String = "job"): VariableValue? = bench.chosen(name)
}

private fun searchedVariable(name: String): ResolvedVariable {
    val options = listOf(option("node"))
    val query = $$"label_values(up{job=~\"$__searchFilter.*\"}, job)"
    return ResolvedVariable(queryVariable(name, query), options, VariableValue.Chosen(options))
}
