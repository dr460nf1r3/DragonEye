package org.dr460nf1r3.dragoneye.core.ui.label

import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LabelChipsTest {
    @get:Rule
    val compose = createComposeRule()

    private val selected = mutableListOf<Pair<String, String>>()

    @Test
    fun `a tap gives the name and the value`() {
        compose.setContent { LabelChips(Labels(LABELS), onSelect = { name, value -> selected += name to value }) }

        compose
            .onNodeWithText("instance: web-1:9100")
            .assertTouchHeightIsEqualTo(48.dp)
            .performClick()

        assertEquals(listOf("instance" to "web-1:9100"), selected)
    }

    @Test
    fun `without a reaction a chip is no button`() {
        compose.setContent { LabelChips(Labels(LABELS)) }

        compose.onNodeWithText("severity: critical").assertIsDisplayed().assertHasNoClickAction()
    }

    @Test
    fun `hidden signs are numbers, and a tap gives the original text`() {
        val labels = mapOf("te\u200Bam" to "safe\u202Egpj.exe", "empty" to "", "unit" to """system\x2dcryptsetup""")
        compose.setContent { LabelChips(Labels(labels), onSelect = { name, value -> selected += name to value }) }

        listOf("""te\u200Bam: safe\u202Egpj.exe""", "empty: \"\"", """unit: system\x2dcryptsetup""").forEach {
            compose.onNodeWithText(it).performClick()
        }

        assertEquals(labels.toList(), selected)
    }

    private companion object {
        val LABELS = mapOf("severity" to "critical", "instance" to "web-1:9100")
    }
}
