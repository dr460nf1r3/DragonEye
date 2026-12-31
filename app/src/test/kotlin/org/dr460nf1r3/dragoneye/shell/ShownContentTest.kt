package org.dr460nf1r3.dragoneye.shell

import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.auth.owner.ScreenOwner
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.ui.navigation.LIST_SCREEN
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.core.ui.navigation.ReportContent
import org.dr460nf1r3.dragoneye.core.ui.navigation.ScreenContent
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertKey
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val DRAGON = ScreenOwner(profile = ProfileId("home"), user = "dragon")
private val PANES = LIST_SCREEN + ListDetailSceneStrategy.listPane(sceneKey = "alerts")

/** What the screens tell the app, with a list, a detail, and the settings, which tell nothing. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp")
class ShownContentTest {
    @get:Rule
    val compose = createComposeRule()

    private val shown = ShownContent()
    private var owner by mutableStateOf(DRAGON)
    private var isLocked by mutableStateOf(false)
    private var value by mutableIntStateOf(0)
    private var shellCompositions = 0
    private lateinit var navigator: Navigator
    private val current get() = compose.runOnIdle { shown.current }

    @Before
    fun showShell() {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                AppShell(
                    state = ShellState.Ready(listOf(AlertListKey())),
                    isMotionRemoved = true,
                    owner = owner,
                    shown = shown,
                    screens = { navigator, _ ->
                        this@ShownContentTest.navigator = navigator
                        shellCompositions++
                        entry<AlertListKey>(metadata = PANES) { Screen(Sample("list")) }
                        entry<AlertKey>(metadata = ListDetailSceneStrategy.detailPane(sceneKey = "alerts")) { key ->
                            Screen(Sample(key.fingerprint, value).takeIf { key.fingerprint != "loading" })
                        }
                        entry<SettingsKey> { Text("settings") }
                    },
                ) { screens ->
                    if (isLocked) Text("locked") else screens()
                }
            }
        }
    }

    @Test
    fun `the content is the one of the open screen, and it is gone after the screen is closed`() {
        assertEquals(Sample("list"), current)

        open("a")
        assertEquals(Sample("a"), current)
        compose.runOnIdle { navigator.open(SettingsKey) }
        assertEquals(null, current)

        repeat(2) { compose.runOnIdle { navigator.back() } }
        assertEquals(Sample("list"), current)
    }

    @Test
    @Config(qualifiers = "w900dp-h800dp")
    fun `a detail counts before the list next to it, and the list counts while the detail has nothing`() {
        open("a")
        assertEquals(Sample("a"), current)
        open("b")
        assertEquals(Sample("b"), current)

        open("loading")
        assertEquals(Sample("list"), current)
    }

    @Test
    fun `another owner and the app lock take the content away`() {
        open("a")
        compose.runOnIdle { isLocked = true }
        assertEquals(null, current)
        compose.runOnIdle { isLocked = false }
        assertEquals(Sample("a"), current)

        compose.runOnIdle { owner = DRAGON.copy(user = "kim") }

        assertEquals(Sample("list"), current)
    }

    @Test
    fun `a new value does not compose the shell again`() {
        open("a")
        val before = compose.runOnIdle { shellCompositions }

        compose.runOnIdle { value = 1 }

        assertEquals(Sample("a", value = 1), current)
        assertEquals(before, compose.runOnIdle { shellCompositions })
    }

    private fun open(alert: String) = compose.runOnIdle { navigator.open(AlertKey(alert)) }

    private data class Sample(
        val name: String,
        val value: Int = 0,
    ) : ScreenContent
}

@Composable
private fun Screen(content: ScreenContent?) {
    ReportContent(content)
    Text("screen")
}
