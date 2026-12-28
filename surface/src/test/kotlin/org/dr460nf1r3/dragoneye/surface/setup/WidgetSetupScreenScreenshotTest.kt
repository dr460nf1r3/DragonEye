package org.dr460nf1r3.dragoneye.surface.setup

import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.surface.setup.SetupState.Content
import org.dr460nf1r3.dragoneye.surface.setup.SetupState.Step
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val PROFILES =
    SetupState(
        step = Step.PROFILE,
        content =
            Content.Choices(
                listOf(
                    SetupChoice(id = "home", title = "Home", detail = "https://grafana.example.org"),
                    SetupChoice(id = "office", title = "Office", detail = "https://monitoring.example.com/grafana"),
                ),
            ),
    )

private val DASHBOARDS =
    SetupState(
        step = Step.DASHBOARD,
        content =
            Content.Choices(
                listOf(
                    SetupChoice(id = "node", title = "Node overview", detail = "Linux", isStarred = true),
                    SetupChoice(id = "traefik", title = "Traefik", detail = null, isStarred = true),
                    SetupChoice(id = "home", title = "Home", detail = null),
                    SetupChoice(id = "postgres", title = "PostgreSQL replication and locks", detail = "Databases"),
                ),
            ),
        isBackPossible = true,
    )

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class WidgetSetupScreenScreenshotTest {
    @Test
    fun profiles() = screen("Setup_profiles", PROFILES)

    @Test
    fun dashboards() = screen("Setup_dashboards", DASHBOARDS)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun locked() = screen("Setup_locked", DASHBOARDS.copy(isValueHidden = true))

    @Test
    @Config(qualifiers = WIDE)
    fun wide() = screen("Setup_wide", DASHBOARDS)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun german() = screen("Setup_german", DASHBOARDS.copy(isValueHidden = true))

    @Test
    fun noPanel() = screen("Setup_noPanel", SetupState(Step.PANEL, Content.Choices(emptyList()), isBackPossible = true))

    @Test
    fun signedOut() = screen("Setup_signedOut", DASHBOARDS.copy(content = Content.Failed(StackError.SignedOut)))

    private fun screen(
        name: String,
        state: SetupState,
    ) = picture(name) { WidgetSetupScreen(state = state, actions = WidgetSetupActions()) }
}
