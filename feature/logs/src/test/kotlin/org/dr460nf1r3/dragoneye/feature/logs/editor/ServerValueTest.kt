package org.dr460nf1r3.dragoneye.feature.logs.editor

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.logs.logql.BuilderQuery
import org.dr460nf1r3.dragoneye.core.logs.logql.LineFilter
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** An attacker can write a value that looks like another one, or one that is too long for a layout. */
@RunWith(RobolectricTestRunner::class)
class ServerValueTest {
    @get:Rule
    val compose = createComposeRule()

    private val turned = "safe\u202Egpj.exe"
    private val long = "x".repeat(200_000)
    private val changes = mutableListOf<BuilderQuery>()

    @Test
    fun `the list shows the turning character and the start of a long value, and gives the exact value`() {
        val chosen = mutableListOf<String>()
        compose.setContent {
            Themed {
                ChoiceList(
                    title = "Values",
                    choices = LabelChoices(label = "host", entries = listOf(turned, long)),
                    search = "",
                    emptyHint = 0,
                    onChoose = { chosen += it },
                    onClose = {},
                ) {}
            }
        }

        compose.onNodeWithText("""safe\u202Egpj.exe""").performClick()
        compose.onNodeWithText("x".repeat(1_000) + "… [200000 ", substring = true).performClick()

        assertEquals(listOf(turned, long), chosen)
    }

    @Test
    fun `each value of the list has a row that looks different`() {
        val values = listOf("prod", "\u001B[0mprod", "\u001B[0m", "", "prod ")
        val chosen = mutableListOf<String>()
        compose.setContent {
            Themed {
                ChoiceList(
                    title = "Values",
                    choices = LabelChoices(label = "host", entries = values),
                    search = "",
                    emptyHint = 0,
                    onChoose = { chosen += it },
                    onClose = {},
                ) {}
            }
        }

        listOf("prod", """\u001B[0mprod""", """\u001B[0m""", "\"\"", """prod\u0020""").forEach { shown ->
            compose.onNodeWithText(shown).performClick()
        }

        assertEquals(values, chosen)
    }

    @Test
    fun `a chip shows the turning character and the start of a long value`() {
        val matcher = LabelMatcher(name = "host", value = turned)
        show(BuilderQuery(listOf(matcher), lineFilters = listOf(LineFilter(long))))

        compose.onNodeWithText("""host="safe\u202Egpj.exe"""").assertExists()
        compose.onNodeWithText("""|= "${"x".repeat(996)}… [200005 """, substring = true).performClick()

        assertEquals(listOf(BuilderQuery(listOf(matcher))), changes)
    }

    @Test
    fun `a filter of a label says to talkback what it shows`() {
        show(BuilderQuery(labelFilters = listOf(LabelMatcher(name = "file", value = turned))))

        compose.onNodeWithContentDescription("""safe\u202Egpj.exe""", substring = true).assertExists()
    }

    private fun show(query: BuilderQuery) =
        compose.setContent {
            Themed {
                BuilderEditor(
                    query = query,
                    choices = LabelChoices(),
                    onAsk = { _, _ -> },
                    onChange = { changes += it },
                )
            }
        }
}
