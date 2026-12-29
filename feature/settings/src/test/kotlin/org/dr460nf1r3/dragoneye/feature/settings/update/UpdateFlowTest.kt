package org.dr460nf1r3.dragoneye.feature.settings.update

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import kotlinx.coroutines.MainScope
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.surface.SurfaceState
import org.dr460nf1r3.dragoneye.core.ui.address.Address
import org.dr460nf1r3.dragoneye.core.ui.address.AddressOpener
import org.dr460nf1r3.dragoneye.core.ui.address.ReleasePage
import org.dr460nf1r3.dragoneye.core.update.ReleaseVersion
import org.dr460nf1r3.dragoneye.core.update.UpdateState
import org.dr460nf1r3.dragoneye.core.update.choose
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.offline.SavedDataViewModel
import org.dr460nf1r3.dragoneye.feature.settings.overview.SettingsRoute
import org.dr460nf1r3.dragoneye.feature.settings.overview.SettingsViewModel
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppearanceSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceUnlock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeKeptStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeOfflineStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.profileDataOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val OLDER = INSTALLED.copy(minor = 1)

@RunWith(RobolectricTestRunner::class)
class UpdateFlowTest {
    @get:Rule
    val compose = createComposeRule()

    private val bench = UpdateBench()
    private val opened = mutableListOf<Address>()

    @Test
    fun `the user turns the check on, checks and opens the page of the new version`() {
        openSettings()
        compose.onNodeWithText("Check now").assertDoesNotExist()

        tap("Look for updates")
        compose.onNodeWithText("Not checked yet").assertExists()
        tap("Check now")
        tap("Open release page")

        assertEquals(listOf<Address>(ReleasePage(ReleaseVersion(major = 1, minor = 4, patch = 1))), opened)
    }

    @Test
    fun `the changes of the new and of the installed version open in a sheet`() {
        bench.turnOn()
        openSettings()
        tap("Check now")

        tap("What is new")
        compose.onNodeWithText("What is new in 1.4.1").assertIsDisplayed()
        compose.onNodeWithText("From the release page on GitHub").assertIsDisplayed()
        compose.onAllNodesWithText("Open release page").onLast().performClick()
        assertEquals(1, opened.size)
    }

    @Test
    fun `the changes of the installed version need no consent`() {
        openSettings()

        tap("Changes in this version")

        compose.onNodeWithText("What is new in 1.2.0").assertIsDisplayed()
        compose.onNodeWithText("Old").assertIsDisplayed()
        assertEquals(0, bench.source.requests)
    }

    @Test
    fun `the card after an update stays until the user has closed its sheet`() {
        openStartAfterUpdate()

        compose.onNodeWithText("What is new").performClick()
        compose.onNodeWithText("Old").assertIsDisplayed()
        assertEquals(OLDER, bench.settings.state.value.known)
        compose
            .onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss))
            .performSemanticsAction(SemanticsActions.Dismiss)

        compose.onNodeWithText("Updated to 1.2.0").assertDoesNotExist()
        assertEquals(INSTALLED, bench.settings.state.value.known)
    }

    @Test
    fun `the user can close the card after an update without its sheet`() {
        openStartAfterUpdate()

        compose.onNodeWithText("Close").performClick()

        compose.onNodeWithText("Updated to 1.2.0").assertDoesNotExist()
    }

    @Test
    fun `the card after an update names the file for the watch`() {
        bench.surfaces.state.value = SurfaceState(hasWatch = true)

        openStartAfterUpdate()

        compose.onNodeWithText("dragoneye-1.2.0-wear.apk", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the question on the start screen goes away with the answer`() {
        bench.settings.state.value = UpdateState(known = INSTALLED)
        openStart()

        compose.onNodeWithText("Not now").performClick()

        compose.onNodeWithText("Look for updates?").assertDoesNotExist()
        assertEquals(UpdateState(known = INSTALLED).choose(isOn = false), bench.settings.state.value)
    }

    private fun openStartAfterUpdate() {
        bench.settings.state.value = UpdateState(known = OLDER).choose(isOn = false)
        openStart()
        compose.onNodeWithText("Updated to 1.2.0").assertIsDisplayed()
    }

    private fun openStart() {
        val model = bench.viewModel(FakeProfileStore(HOME))
        compose.setContent { startNotice(model)?.card() }
    }

    private fun openSettings() {
        val settings =
            SettingsViewModel(
                profiles = FakeProfileStore(),
                sessions = FakeSessions(),
                appLock = FakeAppLockSettings(),
                screenLock = { true },
                unlock = FakeDeviceUnlock(),
                appearance = FakeAppearanceSettings(),
            )
        val kept = FakeKeptStore()
        val offline =
            SavedDataViewModel(
                store = FakeOfflineStore(),
                kept = kept,
                writer = KeptWriter(kept, MainScope()),
                data = profileDataOf { emptySet() },
            )
        val updates = bench.viewModel()
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides AddressOpener { opened += it }) {
                SettingsRoute(
                    onBack = {},
                    onOpenProfile = {},
                    onAddProfile = {},
                    onOpenNotifications = {},
                    viewModel = settings,
                    offline = offline,
                    updateModel = updates,
                )
            }
        }
    }

    private fun tap(text: String) {
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
        compose.onNodeWithText(text).performClick()
    }
}
