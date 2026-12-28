package org.dr460nf1r3.dragoneye.core.ui.address

import android.content.ClipboardManager
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.window.Dialog
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.dr460nf1r3.dragoneye.core.update.ReleaseVersion
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowToast

private const val PAGE = "https://wiki.example.org/down?host=web-1"

@RunWith(AndroidJUnit4::class)
class AddressHostTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val offered = mutableListOf<String>()
    private var isInApp = false

    @Test
    fun `a page opens after the user saw its complete address`() {
        tap(PAGE)
        compose.onNodeWithText("wiki.example.org").assertIsDisplayed()
        compose.onNodeWithText(PAGE).assertIsDisplayed()
        assertNull(started())

        compose.onNodeWithText("Open").performClick()

        assertEquals(Intent.ACTION_VIEW to PAGE, started()?.run { action to dataString })
        compose.onNodeWithText(PAGE).assertDoesNotExist()
    }

    @Test
    fun `the page that opens is exactly the one that the user saw`() {
        tap("HTTPS://Wiki.b\u00FCcher.example/A")
        val shown = "https://wiki.xn--bcher-kva.example/A"
        compose.onNodeWithText(shown).assertIsDisplayed()

        compose.onNodeWithText("Open").performClick()

        assertEquals(shown, started()?.dataString)
    }

    @Test
    fun `back closes the question and opens nothing`() {
        tap(PAGE)
        compose.runOnUiThread {
            (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()
        }
        compose.waitForIdle()

        compose.onNodeWithText(PAGE).assertDoesNotExist()
        assertNull(started())
    }

    @Test
    fun `a tap outside of the question closes it and opens nothing`() {
        tap(PAGE)
        compose.onNodeWithContentDescription("Close sheet").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()

        compose.onNodeWithText(PAGE).assertDoesNotExist()
        assertNull(started())
    }

    @Test
    fun `the address can go to the clipboard`() {
        tap(PAGE)
        compose.onNodeWithText("Copy address").performClick()
        compose.waitForIdle()

        val clipboard = compose.activity.getSystemService(ClipboardManager::class.java)
        assertEquals(PAGE, clipboard.primaryClip?.getItemAt(0)?.text)
        assertNull(started())
    }

    @Test
    fun `a page without encryption and a host with other letters have a warning`() {
        tap("http://\u0430pple.example/")

        compose.onNodeWithText("Not encrypted").assertIsDisplayed()
        compose.onAllNodesWithText("xn--pple-43d.example", substring = true).assertCountEquals(2)
    }

    @Test
    fun `an ordinary page has no warning`() {
        tap(PAGE)

        compose.onNodeWithText("Not encrypted").assertDoesNotExist()
        compose.onNodeWithText("Unusual characters").assertDoesNotExist()
    }

    @Test
    fun `an address for another app cannot open`() {
        tap("intent://scan#Intent;scheme=zxing;end")

        compose.onNodeWithText("This link cannot open").assertIsDisplayed()
        compose.onNodeWithText("Open").assertDoesNotExist()
        compose.onNodeWithText("Copy address").assertIsDisplayed()
    }

    @Test
    fun `an address that the app can show needs no question`() {
        isInApp = true
        tap(PAGE)

        assertEquals(listOf(PAGE), offered)
        compose.onNodeWithText(PAGE).assertDoesNotExist()
        assertNull(started())
    }

    @Test
    fun `the release page opens without a question`() {
        val version = ReleaseVersion(major = 1, minor = 3, patch = 0)
        show(ReleasePage(version))
        compose.onNodeWithText("link").performClick()
        compose.waitForIdle()

        assertEquals(Intent.ACTION_VIEW to version.page, started()?.run { action to dataString })
        assertEquals(emptyList<String>(), offered)
        compose.onNodeWithText("Copy address").assertDoesNotExist()
    }

    /** A text can have a link that no one gave a listener. */
    @Test
    fun `a link that Compose opens itself has the same question`() {
        show(ServerAddress(PAGE))
        compose.onNodeWithText("in a text").performFirstLinkClick()
        compose.waitForIdle()

        compose.onNodeWithText(PAGE).assertIsDisplayed()
        assertNull(started())
    }

    /** Compose decides if a window of its own keeps the locals around it, and this can change with an update. */
    @Test
    fun `a link in a sheet and in a dialog has the same question`() {
        val windows =
            listOf<@Composable (@Composable () -> Unit) -> Unit>(
                { content -> ModalBottomSheet(onDismissRequest = {}) { content() } },
                { content -> Dialog(onDismissRequest = {}, content = content) },
            )
        var shown by mutableStateOf(windows.first())
        compose.setContent {
            Themed {
                AddressHost(onOpenInApp = { false }) {
                    shown {
                        val opener = addressOpener()
                        TextButton(onClick = { opener.open(ServerAddress(PAGE)) }) { Text("link") }
                    }
                }
            }
        }

        windows.forEach { window ->
            shown = window
            compose.waitForIdle()
            compose.onNodeWithText("link").performClick()
            compose.waitForIdle()
            compose.onNodeWithText(PAGE).assertIsDisplayed()
            assertNull(started())
            compose
                .onAllNodesWithContentDescription("Close sheet")
                .onLast()
                .performSemanticsAction(SemanticsActions.OnClick)
            compose.waitForIdle()
        }
    }

    @Test
    fun `a phone without a browser says so`() {
        shadowOf(compose.activity.application).checkActivities(true)
        tap(PAGE)
        compose.onNodeWithText("Open").performClick()

        assertEquals("No app on this phone can open the link", ShadowToast.getTextOfLatestToast())
    }

    private fun started(): Intent? = shadowOf(compose.activity).peekNextStartedActivity()

    private fun tap(address: String) {
        show(ServerAddress(address))
        compose.onNodeWithText("link").performClick()
        compose.waitForIdle()
    }

    private fun show(address: Address) {
        compose.setContent {
            Themed {
                AddressHost(
                    onOpenInApp = { offered.add(it) && isInApp },
                ) {
                    val opener = addressOpener()
                    Column {
                        TextButton(onClick = { opener.open(address) }) { Text("link") }
                        Text(buildAnnotatedString { withLink(LinkAnnotation.Url(PAGE)) { append("in a text") } })
                    }
                }
            }
        }
    }
}
