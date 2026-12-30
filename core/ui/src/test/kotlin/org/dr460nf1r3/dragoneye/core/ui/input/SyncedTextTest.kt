package org.dr460nf1r3.dragoneye.core.ui.input

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTextInput
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The view model of a form gets each text and gives it back, which can be later than the next key. */
@RunWith(RobolectricTestRunner::class)
class SyncedTextTest {
    @get:Rule
    val compose = createComposeRule()

    private val reported = mutableListOf<String>()
    private var value by mutableStateOf("node")
    private val field get() = compose.onNode(hasSetTextAction())

    @Before
    fun show() {
        compose.setContent { Themed { InputField(value, onValueChange = { reported += it }, label = "Label") } }
    }

    @Test
    fun `reports what the user types and nothing else`() {
        field.performTextInput("1")
        compose.waitForIdle()

        assertEquals(listOf("node1"), reported)
    }

    @Test
    fun `a late answer does not remove a key`() {
        type("1", "2")

        answer("node1")
        field.assertTextContains("node12")

        answer("node12")
        field.assertTextContains("node12")
    }

    @Test
    fun `another text of the form replaces the typed one`() {
        type("1")
        answer("node1")

        answer("job")
        field.assertTextContains("job")

        type("s")
        assertEquals("jobs", reported.last())
    }

    @Test
    fun `the form can go back to a text that it already had`() {
        type("1", "2")
        answer("node12")

        answer("node1")
        field.assertTextContains("node1")
    }

    private fun type(vararg keys: String) =
        keys.forEach { key ->
            field.performTextInput(key)
            compose.waitForIdle()
        }

    private fun answer(text: String) {
        value = text
        compose.waitForIdle()
    }
}
