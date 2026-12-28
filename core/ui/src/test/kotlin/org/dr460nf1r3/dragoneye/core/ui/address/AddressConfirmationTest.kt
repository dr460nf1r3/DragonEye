package org.dr460nf1r3.dragoneye.core.ui.address

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.testing.screens.tap
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val PAGE = "https://docs.example/a?b=1"
private const val APP = "intent://scan/"

@RunWith(RobolectricTestRunner::class)
class AddressConfirmationTest {
    @get:Rule
    val compose = createComposeRule()

    private val opened = mutableListOf<String>()
    private var missing = 0

    @Test
    fun `a page opens after the user saw its address, and another address does not even ask`() {
        show { opened += it }

        compose.tap("app")
        compose.onAllNodesWithText("Open").assertCountEquals(0)

        compose.tap("page")
        compose.onNodeWithText(PAGE).assertIsDisplayed()
        assertEquals(emptyList<String>(), opened)
        compose.tap("Open")

        assertEquals(listOf(PAGE), opened)
        assertEquals(0, missing)
    }

    @Test
    fun `the caller knows when the phone has no browser`() {
        show { throw IllegalArgumentException(it) }

        compose.tap("page")
        compose.tap("Open")

        assertEquals(1, missing)
    }

    private fun show(open: (String) -> Unit) {
        val browser =
            object : UriHandler {
                override fun openUri(uri: String) = open(uri)
            }
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides browser) {
                DragonEyeTheme(isMotionRemoved = true) {
                    val openPage = confirmedOpener(onNoBrowser = { missing++ })
                    Column {
                        TextButton(onClick = { openPage(PAGE) }) { Text("page") }
                        TextButton(onClick = { openPage(APP) }) { Text("app") }
                    }
                }
            }
        }
    }
}
