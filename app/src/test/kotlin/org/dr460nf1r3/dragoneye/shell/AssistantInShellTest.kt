package org.dr460nf1r3.dragoneye.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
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

    private var onOpen by mutableStateOf<((BackStackNavigator) -> Unit)?>(null)

    @Test
    fun `each screen has the icon while something opens`() {
        compose.setContent { Shell(onOpen) }
        compose.onNodeWithText("Settings").assertIsDisplayed()
        compose.onNodeWithContentDescription("Assistant").assertDoesNotExist()

        compose.runOnIdle { onOpen = { it.open(ProfileKey("home")) } }
        compose.onNodeWithContentDescription("Assistant").performClick()

        compose.onNodeWithText("Profile").assertIsDisplayed()
        compose.onNodeWithContentDescription("Assistant").assertIsDisplayed()
    }
}

@Composable
private fun Shell(onOpen: ((BackStackNavigator) -> Unit)?) {
    DragonEyeTheme(isMotionRemoved = true) {
        AppShell(
            state = ShellState.Ready(listOf(SettingsKey)),
            isMotionRemoved = true,
            onOpenAssistant = onOpen,
            screens = { _, _ ->
                entry<SettingsKey> { ScreenTopBar(title = "Settings") }
                entry<ProfileKey> { ScreenTopBar(title = "Profile") }
            },
        ) { screens -> screens() }
    }
}
