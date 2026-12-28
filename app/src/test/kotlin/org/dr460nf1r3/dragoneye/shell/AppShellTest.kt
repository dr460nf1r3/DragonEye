package org.dr460nf1r3.dragoneye.shell

import androidx.activity.BackEventCompat
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import org.dr460nf1r3.dragoneye.core.ui.navigation.LIST_SCREEN
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.link.LinkedScreens
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val NOTE = "note"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp")
class AppShellTest {
    @get:Rule
    val compose = createComposeRule()

    private val restoration = StateRestorationTester(compose)
    private val links = Channel<LinkedScreens>(Channel.UNLIMITED)
    private var hasLogs by mutableStateOf(true)
    private var isLocked by mutableStateOf(false)
    private lateinit var dispatcher: OnBackPressedDispatcher

    @Before
    fun showShell() {
        val shownLinks = links.receiveAsFlow()
        restoration.setContent {
            dispatcher = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            DragonEyeTheme(isMotionRemoved = false) {
                AppShell(
                    state = ShellState.Ready(listOf(SettingsKey), hasLogs),
                    isMotionRemoved = false,
                    links = shownLinks,
                    screens = { navigator, _ ->
                        entry<SettingsKey>(
                            metadata = LIST_SCREEN + ListDetailSceneStrategy.listPane(sceneKey = "test"),
                        ) {
                            Button(onClick = { navigator.open(ProfileKey("home")) }) { Text("open") }
                        }
                        entry<LogsKey> { Text("lines") }
                        entry<ProfileKey>(
                            metadata = LIST_SCREEN + ListDetailSceneStrategy.detailPane(sceneKey = "test"),
                        ) { Note() }
                    },
                ) { screens -> if (isLocked) Text("locked") else screens() }
            }
        }
    }

    @Test
    fun `opens a screen and goes back`() {
        openNote()
        compose.onNodeWithText("open").assertDoesNotExist()

        compose.runOnIdle { dispatcher.onBackPressed() }

        compose.onNodeWithText("open").assertIsDisplayed()
        compose.onNodeWithTag(NOTE).assertDoesNotExist()
    }

    @Test
    fun `the back gesture shows the screen before and can be cancelled`() {
        openNote()

        compose.runOnIdle {
            dispatcher.dispatchOnBackStarted(backEvent(progress = 0f))
            dispatcher.dispatchOnBackProgressed(backEvent(progress = 0.5f))
        }
        compose.onNodeWithText("open").assertExists()
        compose.onNodeWithTag(NOTE).assertExists()

        compose.runOnIdle { dispatcher.dispatchOnBackCancelled() }
        compose.onNodeWithTag(NOTE).assertIsDisplayed()
        compose.onNodeWithText("open").assertDoesNotExist()
    }

    @Test
    fun `keeps the screen and the typed text when Android ends the app`() {
        openNote()
        compose.onNodeWithTag(NOTE).performTextInput("draft")

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithTag(NOTE).assertTextContains("draft")
    }

    @Test
    fun `a lock removes the screens and keeps the typed text`() {
        openNote()
        compose.onNodeWithTag(NOTE).performTextInput("draft")

        compose.runOnIdle { isLocked = true }
        compose.onNodeWithTag(NOTE).assertDoesNotExist()

        compose.runOnIdle { isLocked = false }
        compose.onNodeWithTag(NOTE).assertTextContains("draft")
    }

    @Test
    fun `a link opens its screen below the lock`() {
        compose.runOnIdle { isLocked = true }
        compose.runOnIdle { links.trySend(LinkedScreens(listOf(ProfileKey("home")), isAbove = true)) }
        compose.onNodeWithTag(NOTE).assertDoesNotExist()

        compose.runOnIdle { isLocked = false }
        compose.onNodeWithTag(NOTE).assertIsDisplayed()
    }

    @Test
    fun `the logs go away with their data source, and the screens above them stay`() {
        compose.runOnIdle { links.trySend(LinkedScreens(listOf(LogsKey()), isAbove = false)) }
        compose.onNodeWithText("lines").assertIsDisplayed()
        compose.onNodeWithText("Logs").assertIsSelected()
        compose.runOnIdle { links.trySend(LinkedScreens(listOf(ProfileKey("home")), isAbove = true)) }

        compose.runOnIdle { hasLogs = false }
        compose.onNodeWithTag(NOTE).assertIsDisplayed()

        compose.runOnIdle { dispatcher.onBackPressed() }
        compose.onNodeWithText("open").assertIsDisplayed()
        compose.onNodeWithText("lines").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w900dp-h800dp")
    fun `a wide window shows the list next to the detail`() {
        openNote()

        compose.onNodeWithText("open").assertIsDisplayed()
        compose.onNodeWithTag(NOTE).assertIsDisplayed()
    }

    private fun openNote() {
        compose.onNodeWithText("open").performClick()
        compose.onNodeWithTag(NOTE).assertIsDisplayed()
    }

    private fun backEvent(progress: Float) =
        BackEventCompat(touchX = 0f, touchY = 0f, progress = progress, swipeEdge = BackEventCompat.EDGE_LEFT)
}

@Composable
private fun Note() {
    TextField(rememberTextFieldState(), Modifier.testTag(NOTE))
}
