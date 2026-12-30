package org.dr460nf1r3.dragoneye.shell

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import org.dr460nf1r3.dragoneye.backEvent
import org.dr460nf1r3.dragoneye.core.auth.owner.ScreenOwner
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.ui.input.InputField
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.link.LinkedScreens
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val EDITOR = "editor"
private const val EDITOR_LABEL = "Note"
private const val LINK = "linked_host"
private const val TYPED = "typed_host"
private val HOME = ProfileId("home")
private val WORK = ProfileId("work")
private val DRAGON = ScreenOwner(profile = HOME, server = "https://grafana.example.org", user = "dragon")

/** The open screens belong to one user of one profile, like the snapshots and the history. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp")
class OwnedScreensTest {
    @get:Rule
    val compose = createComposeRule()

    private val links = Channel<LinkedScreens>(Channel.UNLIMITED)
    private val shownLinks = links.receiveAsFlow()
    private var owner by mutableStateOf<ScreenOwner?>(DRAGON)
    private var process by mutableStateOf(SaveableStateRegistry(restoredValues = null) { true })
    private var isLocked by mutableStateOf(false)
    private var isRunning by mutableStateOf(true)
    private val models = mutableListOf<ScreenModel>()
    private lateinit var dispatcher: OnBackPressedDispatcher
    private val editor get() = compose.onNodeWithTag(EDITOR)

    @Before
    fun showShell() {
        compose.setContent {
            dispatcher = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            CompositionLocalProvider(LocalSaveableStateRegistry provides process) {
                if (isRunning) {
                    Shell(
                        owner = owner,
                        links = shownLinks,
                        isLocked = isLocked,
                        newModel = { ScreenModel().also(models::add) },
                    )
                }
            }
        }
    }

    @Test
    fun `another profile, another user, another Grafana and the end of the session close all screens`() {
        val others =
            listOf(
                DRAGON.copy(profile = WORK),
                DRAGON.copy(user = "kim"),
                DRAGON.copy(user = null),
                DRAGON.copy(server = "https://other.example.org"),
                ScreenOwner(),
            )
        others.forEach { other ->
            become(DRAGON)
            openScreens()

            become(other)

            showsOnlyTheEmptyStart(other.toString())
        }
    }

    @Test
    fun `the start screen loses its text and each screen its view model`() {
        editor.performTextInput(TYPED)
        openScreens()
        val former = models.toList()

        become(DRAGON.copy(user = "kim"))

        assertEquals(former.map { true }, former.map { it.isCleared })
        assertEquals("only the new start screen", former.size + 1, models.size)
        showsOnlyTheEmptyStart("kim")
    }

    @Test
    fun `a back gesture does not show a screen of the former user`() {
        openScreens()
        compose.runOnIdle {
            dispatcher.dispatchOnBackStarted(backEvent(progress = 0f))
            dispatcher.dispatchOnBackProgressed(backEvent(progress = 0.5f))
        }
        compose.onNodeWithText(LINK).assertExists()

        become(DRAGON.copy(user = "kim"))

        showsOnlyTheEmptyStart("kim")
    }

    @Test
    fun `the first login keeps the screens`() {
        become(DRAGON.copy(user = null))
        openScreens()

        become(DRAGON)

        editor.assertTextContains(TYPED)
    }

    @Test
    fun `the first profile keeps the screens`() {
        become(ScreenOwner())
        openScreens()

        become(DRAGON.copy(user = null))

        editor.assertTextContains(TYPED)
    }

    @Test
    fun `a link that opens without a session stays only for the same user`() {
        mapOf("dragon" to true, "kim" to false).forEach { (user, isKept) ->
            become(DRAGON)
            become(DRAGON.copy(user = null))
            links.trySend(LinkedScreens(HOME, listOf(ConsoleKey(ConsoleQuery(LINK))), isAbove = true))
            compose.onNodeWithText(LINK).assertIsDisplayed()

            restart(DRAGON.copy(user = null))
            become(DRAGON.copy(user = user))

            if (isKept) compose.onNodeWithText(LINK).assertIsDisplayed() else showsOnlyTheEmptyStart(user)
        }
    }

    @Test
    fun `a link of another profile opens above the start screen, after the screens of the first one are closed`() {
        openScreens()
        links.trySend(LinkedScreens(WORK, listOf(ProfileKey("work")), isAbove = true))
        compose.waitForIdle()
        editor.assertTextContains(TYPED)

        become(ScreenOwner(profile = WORK))
        compose.onNodeWithText("profile work").assertIsDisplayed()

        compose.runOnIdle { dispatcher.onBackPressed() }
        showsOnlyTheEmptyStart(WORK.value)
    }

    @Test
    fun `the app lock closes no screen, and another user behind it closes all`() {
        openScreens()

        compose.runOnIdle { isLocked = true }
        editor.assertDoesNotExist()
        compose.runOnIdle { isLocked = false }
        editor.assertTextContains(TYPED)

        compose.runOnIdle { isLocked = true }
        become(DRAGON.copy(user = "kim"))
        editor.assertDoesNotExist()
        compose.runOnIdle { isLocked = false }
        showsOnlyTheEmptyStart("kim")
    }

    @Test
    fun `the end of the process keeps the screens of the same user`() {
        openScreens()

        restart(DRAGON)

        editor.assertTextContains(TYPED)
    }

    @Test
    fun `after the end of the process another user and a session that is over find no screen`() {
        listOf("kim", null).forEach { user ->
            become(DRAGON)
            openScreens()

            restart(DRAGON.copy(user = user))

            showsOnlyTheEmptyStart(user.orEmpty())
        }
    }

    @Test
    fun `after the end of the process no screen opens before its user is known`() {
        openScreens()

        restart(null)
        editor.assertDoesNotExist()

        become(DRAGON)
        editor.assertTextContains(TYPED)
    }

    private fun openScreens() {
        compose.onNodeWithText("open query").performClick()
        compose.onNodeWithText("open profile").performClick()
        editor.performTextInput(TYPED)
        assertEquals("the state has the texts first", listOf(LINK, TYPED), savedTexts())
    }

    private fun showsOnlyTheEmptyStart(next: String) {
        compose.waitForIdle()
        compose.onNodeWithText("start").assertIsDisplayed()
        editor.assertTextEquals(EDITOR_LABEL, "")
        assertEquals("saved for $next", emptyList<String>(), savedTexts())
        assertEquals(
            "back leaves the app for $next",
            false,
            compose.runOnIdle { dispatcher.hasEnabledCallbacks() },
        )
    }

    private fun become(next: ScreenOwner?) {
        owner = next
        compose.waitForIdle()
    }

    private fun restart(next: ScreenOwner?) {
        val saved = compose.runOnIdle { process.performSave() }
        isRunning = false
        compose.waitForIdle()
        owner = next
        process = SaveableStateRegistry(saved) { true }
        isRunning = true
        compose.waitForIdle()
    }

    private fun savedTexts(): List<String> {
        val saved = textsInTree(compose.runOnIdle { process.performSave() }).joinToString()
        return listOf(LINK, TYPED).filter { it in saved }
    }
}

private fun textsInTree(saved: Any?): List<String> =
    when (saved) {
        is Map<*, *> -> saved.values.flatMap(::textsInTree)
        is Iterable<*> -> saved.flatMap(::textsInTree)
        is State<*> -> textsInTree(saved.value)
        else -> listOfNotNull(saved?.toString())
    }

@Composable
private fun Shell(
    owner: ScreenOwner?,
    links: Flow<LinkedScreens>,
    isLocked: Boolean,
    newModel: () -> ScreenModel,
) {
    DragonEyeTheme(isMotionRemoved = true) {
        AppShell(
            state = ShellState.Ready(listOf(SettingsKey)),
            isMotionRemoved = true,
            links = links,
            owner = owner,
            screens = { navigator, _ ->
                entry<SettingsKey> { Screen("start", navigator, newModel) }
                entry<ProfileKey> { Screen("profile ${it.id}", navigator, newModel) }
                entry<ConsoleKey> { Screen(it.query?.expression.orEmpty(), navigator, newModel) }
            },
        ) { screens -> if (isLocked) Text("locked") else screens() }
    }
}

@Composable
private fun Screen(
    title: String,
    navigator: Navigator,
    newModel: () -> ScreenModel,
) {
    viewModel<ScreenModel> { newModel() }
    Column {
        Text(title)
        InputField(rememberTextFieldState(), EDITOR_LABEL, Modifier.testTag(EDITOR))
        Button(onClick = { navigator.open(ConsoleKey(ConsoleQuery(LINK))) }) { Text("open query") }
        Button(onClick = { navigator.open(ProfileKey("home")) }) { Text("open profile") }
    }
}
