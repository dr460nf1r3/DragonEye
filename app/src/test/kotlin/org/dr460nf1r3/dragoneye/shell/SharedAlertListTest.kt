package org.dr460nf1r3.dragoneye.shell

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.auth.owner.ScreenOwner
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.ui.input.InputField
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertKey
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.link.LinkedScreens
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val LABEL = "Place"
private const val PLACE = "the_seventh_row"
private val HOME = ScreenOwner(ProfileId("home"), server = "https://grafana.example.org", user = "dragon")
private val WORK = ScreenOwner(ProfileId("work"), server = "https://work.example.org", user = "kim")

/** The alert list of all profiles stays below an alert, also if the alert makes another profile the active one. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp")
class SharedAlertListTest {
    @get:Rule
    val compose = createComposeRule()

    private val run = ShellRun(compose)
    private val editor get() = run.editor
    private var owner by mutableStateOf<ScreenOwner?>(HOME)
    private var all by mutableStateOf<AllOwners?>(AllOwners(listOf(HOME, WORK), isShared = true))

    @Before
    fun showShell() {
        run.show { links, newModel -> Shell(owner = owner, all = all, links = links, newModel = newModel) }
        open(HOME, AlertListKey())
        editor.performTextInput(PLACE)
    }

    @Test
    fun `back from an alert of another profile leads to the same place of the list`() {
        val list = run.models.last()
        open(WORK, AlertKey("a1", profile = "work"))
        become(WORK)
        compose.onNodeWithText("alert a1").assertIsDisplayed()

        goBack()

        compose.onNodeWithText("list").assertIsDisplayed()
        editor.assertTextContains(PLACE)
        assertEquals("the list keeps what it read", false, list.isCleared)

        goBack()
        compose.onNodeWithText("start").assertIsDisplayed()
    }

    @Test
    fun `an alert of the former profile closes, and the list below it stays`() {
        open(HOME, AlertKey("a1", profile = "home"))
        val alert = run.models.last()

        become(WORK)

        compose.onNodeWithText("list").assertIsDisplayed()
        editor.assertTextContains(PLACE)
        assertEquals(true, alert.isCleared)
    }

    @Test
    fun `the end of a session keeps the list, because the other profiles stay in use`() {
        val ended = HOME.copy(user = null)

        become(ended, AllOwners(listOf(ended, WORK), isShared = true))

        editor.assertTextContains(PLACE)
    }

    @Test
    fun `another user or another Grafana of any profile and its deletion replace the list`() {
        val changes =
            listOf(
                listOf(HOME, WORK.copy(user = "robin")),
                listOf(HOME, WORK.copy(server = "https://other.example.org")),
                listOf(HOME.copy(user = "robin"), WORK),
                listOf(HOME),
            )
        changes.forEach { owners ->
            become(HOME, AllOwners(listOf(HOME, WORK), isShared = true))
            if (!run.hasWayBack) open(HOME, AlertListKey())
            editor.performTextInput(PLACE)
            val list = run.models.last()

            become(owners.first(), AllOwners(owners, isShared = owners.size > 1))

            assertEquals("$owners", true, list.isCleared)
            editor.assertTextEquals(LABEL, "")
        }
    }

    @Test
    fun `a new user after the end of the session replaces the list`() {
        val ended = WORK.copy(user = null)
        become(HOME, AllOwners(listOf(HOME, ended), isShared = true))

        become(HOME, AllOwners(listOf(HOME, WORK.copy(user = "robin")), isShared = true))

        editor.assertTextEquals(LABEL, "")
    }

    @Test
    fun `a list of one profile closes with its profile`() {
        become(HOME, AllOwners(listOf(HOME, WORK), isShared = false))

        become(WORK, AllOwners(listOf(HOME, WORK), isShared = false))

        compose.onNodeWithText("start").assertIsDisplayed()
    }

    @Test
    fun `the end of the process keeps the list, but no other user sees it`() {
        restart()
        compose.onNodeWithText("list").assertDoesNotExist()
        become(HOME, AllOwners(listOf(HOME, WORK), isShared = true))
        editor.assertTextContains(PLACE)

        restart()
        become(HOME, AllOwners(listOf(HOME, WORK.copy(user = "robin")), isShared = true))
        editor.assertTextEquals(LABEL, "")
    }

    private fun open(
        profile: ScreenOwner,
        screen: NavKey,
    ) {
        run.open(LinkedScreens(checkNotNull(profile.profile), listOf(screen), isAbove = true))
    }

    private fun become(
        next: ScreenOwner,
        nextAll: AllOwners? = all,
    ) {
        compose.runOnIdle {
            owner = next
            all = nextAll
        }
        compose.waitForIdle()
    }

    private fun goBack() = run.onBack { onBackPressed() }

    private fun restart() =
        run.restart {
            owner = null
            all = null
        }
}

@Composable
private fun Shell(
    owner: ScreenOwner?,
    all: AllOwners?,
    links: Flow<LinkedScreens>,
    newModel: () -> ScreenModel,
) {
    val screens: Screens = { _, _ ->
        entry<SettingsKey> { Screen("start", newModel) }
        entry<AlertListKey> { Screen("list", newModel) }
        entry<AlertKey> { Screen("alert ${it.fingerprint}", newModel) }
    }
    val start = ShellState.Ready(listOf(SettingsKey))
    DragonEyeTheme(isMotionRemoved = true) {
        AppShell(
            state = start,
            isMotionRemoved = true,
            screens = screens,
            links = links,
            owner = owner,
            all = all,
        ) { it() }
    }
}

@Composable
private fun Screen(
    title: String,
    newModel: () -> ScreenModel,
) {
    viewModel<ScreenModel> { newModel() }
    Column {
        Text(title)
        InputField(rememberTextFieldState(), LABEL, Modifier.testTag(EDITOR))
    }
}
