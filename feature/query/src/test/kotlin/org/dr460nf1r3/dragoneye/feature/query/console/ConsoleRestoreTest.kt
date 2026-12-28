package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.SavedStateHandle
import org.dr460nf1r3.dragoneye.feature.query.listing.open
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleLinks
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class ConsoleRestoreTest {
    @get:Rule
    val compose = createComposeRule()

    private val environment = ConsoleEnvironment()
    private val restoration = StateRestorationTester(compose)
    private val editor get() = compose.onNode(hasSetTextAction())

    @Test
    fun `a rotation keeps the text and the cursor`() {
        val viewModel = environment.open()
        assertKept { viewModel }
    }

    @Test
    fun `the end of the process keeps the text and the cursor`() {
        val saved = SavedStateHandle()
        assertKept { environment.open(saved = saved) }
    }

    private fun assertKept(viewModel: () -> ConsoleViewModel) {
        compose.open(restoration) {
            ConsoleRoute(
                key = ConsoleKey(),
                onBack = {},
                links = ConsoleLinks(),
                isSignedOut = false,
                viewModel = remember { viewModel() },
            )
        }
        editor.performTextInput("rate(up)")
        editor.performTextInputSelection(TextRange(5))
        restoration.emulateSavedInstanceStateRestore()

        editor.performTextInput("node_")
        editor.assertTextEquals("rate(node_up)")
    }
}
