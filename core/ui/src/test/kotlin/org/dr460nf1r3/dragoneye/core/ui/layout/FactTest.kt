package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FactTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a value with a megabyte does not stop the app`() {
        compose.setContent { Themed { Fact(name = "summary", value = "x".repeat(1_000_000)) } }

        compose.onNodeWithText("summary").assertTextEquals("summary", "x".repeat(LONGEST_FACT - 1) + "…")
    }
}
