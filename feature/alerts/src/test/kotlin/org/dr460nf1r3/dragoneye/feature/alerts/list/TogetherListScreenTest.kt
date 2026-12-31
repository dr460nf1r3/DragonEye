package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.layout.BarMenu
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.feature.alerts.AlertBench
import org.dr460nf1r3.dragoneye.feature.alerts.CLUB
import org.dr460nf1r3.dragoneye.feature.alerts.WORK
import org.dr460nf1r3.dragoneye.feature.alerts.alert
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertLinks
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.alerts.show
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val NO_ALERTS = "Alertmanager has no alert that fires."
private const val ALERT = "web-1 does not answer"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h1200dp")
class TogetherListScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val bench = AlertBench(alert(), others = listOf(WORK, CLUB))
    private val opened = mutableListOf<Pair<ProfileId, Fingerprint>>()
    private val profiles = mutableListOf<ProfileId>()
    private var silenceLists = 0

    @Test
    fun `the same alert of two profiles is two rows, and each one opens its own`() {
        bench.serverOf(WORK).source.alerts += alert()
        show()
        compose.onAllNodesWithText(ALERT).assertCountEquals(2)

        compose.onAllNodesWithText(ALERT).onLast().performClick()

        assertEquals(listOf(WORK.id to alert().fingerprint), opened)
    }

    @Test
    fun `the name of a signed out profile leads to its login`() {
        bench.serverOf(CLUB).source.error = StackError.SignedOut
        show()
        compose.onNodeWithText(ALERT).assertIsDisplayed()

        compose.onNodeWithText("Signed out").performClick()

        assertEquals(listOf(CLUB.id), profiles)
    }

    @Test
    fun `a server that does not answer says so below its name, and the list does not say that all is well`() {
        bench.source.alerts.clear()
        bench.serverOf(WORK).source.error = StackError.Unreachable
        show()

        compose.onNodeWithText("Server not reachable").assertIsDisplayed()
        compose.onNodeWithText(NO_ALERTS).assertDoesNotExist()

        bench.serverOf(WORK).source.error = null
        compose.onNodeWithText("Try again").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Server not reachable").assertDoesNotExist()
        compose.onNodeWithText(NO_ALERTS).assertIsDisplayed()
    }

    @Test
    fun `the tile of a chosen severity still ends the filter after the last alert has ended`() {
        bench.source.alerts.clear()
        show(ListChoice().withSeverity(AlertSeverity.CRITICAL))

        compose.onNodeWithText("Critical").assertIsOn().performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Critical").assertDoesNotExist()
        compose.onNodeWithText(NO_ALERTS).assertIsDisplayed()
    }

    @Test
    fun `the silences move into the menu next to the button of the profile`() {
        show()
        compose.onNodeWithContentDescription("Silences").assertDoesNotExist()

        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Silences").performClick()

        assertEquals(1, silenceLists)
    }

    private fun show(choice: ListChoice = ListChoice()) {
        val viewModel = bench.list()
        viewModel.choose(choice)
        compose.show {
            AlertListRoute(
                key = AlertListKey(),
                onBack = {},
                links =
                    AlertLinks(
                        onOpenAlert = { profile, alert -> opened += profile to alert },
                        onOpenProfile = { profiles += it },
                        onOpenSilences = { silenceLists++ },
                    ),
                menu = BarMenu(text = "All", clickLabel = "Change the profile", menu = Menu()),
                viewModel = viewModel,
            )
        }
    }
}
