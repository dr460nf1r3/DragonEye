package org.dr460nf1r3.dragoneye.core.ui.input

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.ui.choice.SearchField
import org.dr460nf1r3.dragoneye.core.ui.matcher.MatcherFields
import org.dr460nf1r3.dragoneye.core.ui.matcher.Matchers
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val FIELD = "field"
private const val LABEL = "Address"
private const val HINT = "The address of the server"

@RunWith(RobolectricTestRunner::class)
class InputFieldTest {
    @get:Rule
    val compose = createComposeRule()

    private val tag = Modifier.testTag(FIELD)

    @Test
    fun `TalkBack reads the label and the problem of a field with a state`() =
        assertProblem {
            InputField(state = TextFieldState("a"), label = LABEL, modifier = tag, hint = HINT, problem = PROBLEM)
        }

    @Test
    fun `TalkBack reads the label and the problem of a field with a value`() =
        assertProblem {
            InputField(value = "a", onValueChange = {}, label = LABEL, modifier = tag, hint = HINT, problem = PROBLEM)
        }

    @Test
    fun `TalkBack reads the label and the problem of a secret`() =
        assertProblem {
            SecretInputField(
                state = TextFieldState("a"),
                label = LABEL,
                isVisible = true,
                modifier = tag,
                hint = HINT,
                problem = PROBLEM,
            )
        }

    @Test
    fun `TalkBack reads the label and the problem of a field with the problem below its row`() {
        show { MatcherFields(Matchers(listOf(LabelMatcher(name = "", value = ""))), hasInvalid = true, onChange = {}) }

        compose.onNode(hasText("Label") and hasProblem("Enter the name of a label")).assertExists()
    }

    @Test
    fun `a field without a problem has its hint and no error`() {
        show { InputField(state = TextFieldState("a"), label = LABEL, modifier = tag, hint = HINT) }

        val field = compose.onNodeWithTag(FIELD)
        field.assertTextContains(HINT)
        field.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
    }

    @Test
    fun `TalkBack reads what a search is for, also after the text hides the placeholder`() {
        show { SearchField(TextFieldState("post"), placeholder = "Search dashboards", modifier = tag) }

        compose.onNodeWithTag(FIELD).assertContentDescriptionEquals("Search dashboards")
    }

    private fun assertProblem(field: @Composable () -> Unit) {
        show(field)

        compose.onNodeWithTag(FIELD).assertTextContains(LABEL).assert(hasProblem(PROBLEM))
        compose.onNodeWithText(HINT).assertDoesNotExist()
        compose
            .onNodeWithText(PROBLEM, useUnmergedTree = true)
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.HideFromAccessibility))
    }

    private fun hasProblem(text: String) = SemanticsMatcher.expectValue(SemanticsProperties.Error, text)

    private fun show(content: @Composable () -> Unit) = compose.setContent { Themed(content = content) }
}
