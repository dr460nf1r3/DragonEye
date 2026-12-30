package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.settings.DRAGON
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.WORK
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val CLUB = HOME.copy(id = ProfileId("club"), name = "Club")

@RunWith(RobolectricTestRunner::class)
class ProfileSelectorTest {
    @get:Rule
    val compose = createComposeRule()

    private val sessions = FakeSessions().apply { setState(HOME.id, DRAGON) }
    private val button = hasText("Home") and hasClickAction()

    @Test
    fun `the button needs two profiles, also when one is added or removed`() {
        val profiles = show(HOME)
        compose.onAllNodes(button).assertCountEquals(0)

        runBlocking { profiles.save(WORK) }
        compose.onNode(button).assertIsDisplayed()

        runBlocking { profiles.delete(WORK.id) }
        compose.onAllNodes(button).assertCountEquals(0)
    }

    @Test
    fun `the menu has all profiles in their order, and the active one is chosen`() {
        show(HOME, CLUB, WORK)

        compose.onNode(button).performClick()

        val rows = compose.onAllNodes(isSelectable())
        rows.assertCountEquals(3)
        listOf("Home", "Club", "Work").forEachIndexed { index, name -> rows[index].assertTextContains(name) }
        compose.onNode(hasText("Home") and hasText("Signed in as Dragon")).assertIsSelected()
    }

    @Test
    fun `a profile without a login says so and can be chosen`() {
        val profiles = show(HOME, WORK)
        compose.onNode(button).performClick()

        compose.onNode(hasText("Work") and hasText("Signed out")).performClick()

        assertEquals(WORK, runBlocking { profiles.active.first() })
        compose.onNodeWithText("Work").assertIsDisplayed()
        compose.onNodeWithText("Home").assertDoesNotExist()
    }

    private fun show(vararg profiles: Profile): FakeProfileStore {
        val store = FakeProfileStore(*profiles)
        val viewModel = ProfileSelectorViewModel(store, sessions)
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) { ScreenTopBar("Dashboards", menu = profileSelector(viewModel)) }
        }
        return store
    }
}
