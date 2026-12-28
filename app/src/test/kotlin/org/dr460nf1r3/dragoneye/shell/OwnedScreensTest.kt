package org.dr460nf1r3.dragoneye.shell

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val EDITOR = "editor"
private const val LINK = "linked_host"
private const val TYPED = "typed_host"
private val HOME = ProfileId("home")
private val DRAGON = QueryOwner(profile = HOME, server = "https://grafana.example.org", user = "dragon")

/** The open screens with queries belong to one user of one profile, like the history. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp")
class OwnedScreensTest {
    @get:Rule
    val compose = createComposeRule()

    private var owner by mutableStateOf<QueryOwner?>(DRAGON)
    private var process by mutableStateOf(SaveableStateRegistry(restoredValues = null) { true })
    private var closed = 0
    private var isRunning by mutableStateOf(true)
    private val editor get() = compose.onNodeWithTag(EDITOR)

    @Before
    fun showShell() {
        compose.setContent {
            CompositionLocalProvider(LocalSaveableStateRegistry provides process) {
                if (isRunning) Shell(owner, onClose = { closed++ })
            }
        }
    }

    @Test
    fun `another profile, another user, another Grafana and the end of the session take the queries`() {
        val others =
            listOf(
                DRAGON.copy(profile = ProfileId("work")),
                DRAGON.copy(user = "kim"),
                DRAGON.copy(user = null),
                DRAGON.copy(server = "https://other.example.org"),
                QueryOwner(),
            )
        openQuery()
        others.forEach { other ->
            become(DRAGON)
            compose.onNodeWithText("query").performClick()
            editor.performTextInput(TYPED)

            become(other)

            editor.assertTextEquals("")
            assertEquals("saved for $other", emptyList<String>(), savedQueries())
        }
    }

    @Test
    fun `the queries below another screen go too, and that screen keeps its text`() {
        openQuery()
        compose.onNodeWithText("profile").performClick()
        editor.performTextInput("Home")

        become(DRAGON.copy(user = null))

        editor.assertTextContains("Home")
        assertEquals(emptyList<String>(), savedQueries())
    }

    @Test
    fun `the console of the bar is empty for another user`() {
        compose.onNodeWithText("console").performClick()
        editor.performTextInput(TYPED)

        become(DRAGON.copy(user = "kim"))

        editor.assertTextEquals("")
        assertEquals(emptyList<String>(), savedQueries())
    }

    /** A screen that closes for one frame loses a message that it shows. */
    @Test
    fun `another user does not close the other screens, also after the end of the process`() {
        compose.onNodeWithText("profile").performClick()
        restart(DRAGON)
        val before = closed

        become(DRAGON.copy(user = null))

        assertEquals(before, closed)
    }

    @Test
    fun `the first login keeps the query`() {
        become(DRAGON.copy(user = null))
        openQuery()

        become(DRAGON)

        editor.assertTextContains(TYPED, substring = true)
    }

    @Test
    fun `the end of the process keeps the queries of the same user`() {
        openQuery()

        restart(DRAGON)

        editor.assertTextContains(TYPED, substring = true)
    }

    @Test
    fun `after the end of the process another user finds no query`() {
        openQuery()

        restart(DRAGON.copy(user = "kim"))

        editor.assertTextEquals("")
        assertEquals(emptyList<String>(), savedQueries())
    }

    @Test
    fun `after the end of the process no screen opens before its user is known`() {
        openQuery()

        restart(null)
        editor.assertDoesNotExist()

        become(DRAGON)
        editor.assertTextContains(TYPED, substring = true)
    }

    @Test
    fun `a query that was not on the screen before the end of the process goes too`() {
        openQuery()
        compose.onNodeWithText("profile").performClick()

        restart(DRAGON.copy(user = null))

        assertEquals(emptyList<String>(), savedQueries())
    }

    private fun openQuery() {
        compose.onNodeWithText("query").performClick()
        editor.performTextInput(TYPED)
        assertEquals("the state has the queries first", listOf(LINK, TYPED), savedQueries())
    }

    private fun become(next: QueryOwner?) {
        owner = next
        compose.waitForIdle()
    }

    private fun restart(next: QueryOwner?) {
        val saved = compose.runOnIdle { process.performSave() }
        isRunning = false
        compose.waitForIdle()
        owner = next
        process = SaveableStateRegistry(saved) { true }
        isRunning = true
        compose.waitForIdle()
    }

    private fun savedQueries(): List<String> {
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
    owner: QueryOwner?,
    onClose: () -> Unit,
) {
    DragonEyeTheme(isMotionRemoved = true) {
        AppShell(
            state = ShellState.Ready(listOf(SettingsKey)),
            isMotionRemoved = true,
            owner = owner,
            screens = { navigator, _ ->
                entry<SettingsKey> { Field("", navigator) }
                entry<ProfileKey> {
                    Field("", navigator)
                    val currentOnClose by rememberUpdatedState(onClose)
                    DisposableEffect(Unit) { onDispose { currentOnClose() } }
                }
                entry<ConsoleKey> { Field(it.query?.expression.orEmpty(), navigator) }
            },
        ) { screens -> screens() }
    }
}

@Composable
private fun Field(
    first: String,
    navigator: Navigator,
) {
    Column {
        TextField(rememberTextFieldState(first), Modifier.testTag(EDITOR))
        Button(onClick = { navigator.open(ConsoleKey(ConsoleQuery(LINK))) }) { Text("query") }
        Button(onClick = { navigator.open(ConsoleKey()) }) { Text("console") }
        Button(onClick = { navigator.open(ProfileKey("home")) }) { Text("profile") }
    }
}
