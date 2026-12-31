package org.dr460nf1r3.dragoneye.core.ui.markdown

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performFirstLinkClick
import org.dr460nf1r3.dragoneye.core.ui.address.Address
import org.dr460nf1r3.dragoneye.core.ui.address.AddressOpener
import org.dr460nf1r3.dragoneye.core.ui.address.ServerAddress
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FormattedContentTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a link asks the confirmation of the app`() {
        val asked = mutableListOf<Address>()
        show(formattedText("See [the page](https://example.org/a)."), AddressOpener { asked += it })

        compose.onNodeWithText("See the page.").performFirstLinkClick()

        assertEquals(listOf<Address>(ServerAddress("https://example.org/a")), asked)
    }

    @Test
    fun `only complete code has its action`() {
        val text = listOf("```promql", "up", "```", "text", "```promql", "up{").joinToString("\n")
        show(formattedText(text, isOpen = true)) { Text("Open ${it.text}") }

        compose.onNodeWithText("Open up").assertExists()
        compose.onAllNodesWithText("Open", substring = true).assertCountEquals(1)
    }

    /** The user would otherwise take the part for the whole. */
    @Test
    fun `the text says how much of it is missing`() {
        val names = "a|".repeat(21) + "\n" + "-|".repeat(21) + "\n"
        val texts =
            mapOf(
                "- a\n".repeat(301) to "1 more item of the list is not shown",
                "a|b\n-|-\n" + "1|2\n".repeat(301) to "2 more rows of the table are not shown",
                names to "1 more column of the table is not shown",
                "a\n".repeat(2_003).trim() to "3 more lines are not shown",
            )
        var shown by mutableStateOf(FormattedText(emptyList()))
        compose.setContent {
            Themed {
                CompositionLocalProvider(LocalUriHandler provides AddressOpener {}) { FormattedContent(shown) }
            }
        }

        texts.forEach { (source, notice) ->
            shown = formattedText(source)
            compose.onNodeWithText(notice).assertExists()
        }
    }

    private fun show(
        text: FormattedText,
        opener: AddressOpener = AddressOpener {},
        action: @Composable (CodeText) -> Unit = {},
    ) = compose.setContent {
        Themed {
            CompositionLocalProvider(LocalUriHandler provides opener) { FormattedContent(text, codeAction = action) }
        }
    }
}
