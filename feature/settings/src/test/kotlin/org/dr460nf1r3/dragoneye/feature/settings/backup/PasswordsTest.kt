package org.dr460nf1r3.dragoneye.feature.settings.backup

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PasswordsTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var passwords: Passwords

    @Test
    fun `the end of the form empties both fields and their history`() {
        var isOpen by mutableStateOf(true)
        compose.setContent { if (isOpen) passwords = rememberPasswords() }
        type()

        isOpen = false
        compose.waitForIdle()

        listOf(passwords.first, passwords.repeated).forEach { field ->
            assertEquals("", field.text.toString())
            assertFalse(field.undoState.canUndo)
        }
    }

    /** Android writes the saved state to a file that is not encrypted by the app. */
    @Test
    fun `no password is in the saved state`() {
        val state = StateRestorationTester(compose)
        state.setContent { passwords = rememberPasswords() }
        type()

        state.emulateSavedInstanceStateRestore()

        compose.runOnIdle { assertEquals("", passwords.first.text.toString()) }
    }

    private fun type() {
        compose.runOnIdle {
            passwords.first.setTextAndPlaceCursorAtEnd("secret")
            passwords.repeated.setTextAndPlaceCursorAtEnd("secret")
        }
    }
}
