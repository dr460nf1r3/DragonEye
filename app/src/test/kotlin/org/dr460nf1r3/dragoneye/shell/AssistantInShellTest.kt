package org.dr460nf1r3.dragoneye.shell

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatLinks
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.navigation.BackStackNavigator
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AssistantInShellTest {
    @get:Rule
    val compose = createComposeRule()

    private var links by mutableStateOf<((BackStackNavigator) -> ChatLinks)?>(null)

    @Test
    fun `each screen has the icon while the assistant is on`() {
        compose.setContent { Shell(links) }
        compose.onNodeWithText("Settings").assertIsDisplayed()
        compose.onNodeWithContentDescription("Assistant").assertDoesNotExist()

        compose.runOnIdle { links = { NO_LINKS } }
        compose.onNodeWithContentDescription("Assistant").assertIsDisplayed()
        compose.onNodeWithText("Next").performClick()
        compose.onNodeWithText("Profile").assertIsDisplayed()
        compose.onNodeWithContentDescription("Assistant").assertIsDisplayed()

        compose.runOnIdle { links = null }
        compose.onNodeWithText("Profile").assertIsDisplayed()
        compose.onNodeWithContentDescription("Assistant").assertDoesNotExist()
    }

    @Test
    fun `a screen keeps its state when the assistant goes on`() {
        compose.setContent { Shell(links) }
        compose.onNodeWithText("Taps: 0").performClick()

        compose.runOnIdle { links = { NO_LINKS } }

        compose.onNodeWithText("Taps: 1").assertIsDisplayed()
    }
}

@Composable
private fun Shell(links: ((BackStackNavigator) -> ChatLinks)?) {
    DragonEyeTheme(isMotionRemoved = true) {
        AppShell(
            state = ShellState.Ready(listOf(SettingsKey)),
            isMotionRemoved = true,
            chatLinks = links,
            screens = { navigator, _ ->
                entry<SettingsKey> {
                    var taps by remember { mutableIntStateOf(0) }
                    Column {
                        ScreenTopBar(title = "Settings")
                        Text(text = "Next", modifier = Modifier.clickable { navigator.open(ProfileKey("home")) })
                        Text(text = "Taps: $taps", modifier = Modifier.clickable { taps++ })
                    }
                }
                entry<ProfileKey> { ScreenTopBar(title = "Profile") }
            },
        ) { screens -> screens() }
    }
}
