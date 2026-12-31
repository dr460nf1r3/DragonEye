package org.dr460nf1r3.dragoneye.feature.assistant.setup

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.feature.assistant.CLOUD
import org.dr460nf1r3.dragoneye.feature.assistant.name
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.press
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ConnectScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val changes = mutableListOf<ConnectionForm>()
    private val offers = mutableListOf<ConnectionId>()
    private val actions = ConnectActions(onChange = { changes += it }, onOffer = { offers += it })

    @Test
    fun `the address of the provider is only a proposal`() {
        show(ConnectState.Editing())

        compose.press(FormFormat.ANTHROPIC.address)

        assertEquals(listOf(ConnectionForm(address = FormFormat.ANTHROPIC.address)), changes)
    }

    @Test
    fun `a stored connection is one tap away`() {
        show(ConnectState.Editing(offered = listOf(CLOUD.name())))

        compose.press(CLOUD.model)

        assertEquals(listOf(CLOUD.id), offers)
    }

    @Test
    fun `the key cannot change during the check`() {
        show(ConnectState.Editing(step = ConnectStep.Checking))

        compose.onNodeWithText("API key").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Check and turn on").assertDoesNotExist()
    }

    private fun show(state: ConnectState) =
        compose.setContent { Themed { ConnectScreen(state, TextFieldState(), actions) } }
}
