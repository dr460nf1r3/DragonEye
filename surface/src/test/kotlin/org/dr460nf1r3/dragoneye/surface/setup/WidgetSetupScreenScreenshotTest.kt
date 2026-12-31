package org.dr460nf1r3.dragoneye.surface.setup

import org.dr460nf1r3.dragoneye.core.dashboard.model.ListedPanel.Refusal
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.variableview.VariableLookup
import org.dr460nf1r3.dragoneye.core.variableview.VariableSource
import org.dr460nf1r3.dragoneye.surface.setup.SetupState.Content
import org.dr460nf1r3.dragoneye.surface.setup.SetupState.Step
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.dr460nf1r3.dragoneye.testing.fakes.switchVariable
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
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

private val PANELS =
    SetupState(
        step = Step.PANEL,
        content =
            Content.Choices(
                listOf(
                    SetupChoice(id = "1", title = "CPU load", detail = "All cores of the node"),
                    SetupChoice(id = "2", title = "Last error", detail = null, refusal = Refusal.CONFIDENTIAL),
                    SetupChoice(id = "4", title = "Load per rack", detail = null, refusal = Refusal.TRANSFORMATION),
                    SetupChoice(id = "3", title = "Errors per hour", detail = null),
                ),
            ),
        isBackPossible = true,
    )

private val HOST = customVariable("host", listOf("web-1.example", "web-2.example"), label = "Host")
private val VALUES =
    Content.Variables(
        panel = "CPU load",
        source =
            VariableSource(
                dashboard = listOf(HOST, switchVariable("debug")),
                sections = mapOf(SectionKey("disks") to listOf(customVariable("disk", listOf("sda"), label = "Disk"))),
                isChanged = true,
            ),
    )
private val VARIABLES = SetupState(step = Step.VARIABLES, content = VALUES, isBackPossible = true)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class WidgetSetupScreenScreenshotTest {
    @Test
    fun profiles() = screen("Setup_profiles", PROFILES)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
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
    fun logLines() = screen("Setup_logLines", PANELS)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun logLinesInTheDark() = screen("Setup_logLines_dark", PANELS)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun logLinesInGerman() = screen("Setup_logLines_german", PANELS)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun values() = screen("Setup_values", VARIABLES)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun valuesWithoutThePanel() =
        screen("Setup_values_missing_dark", VARIABLES.copy(content = VALUES.copy(isPanelMissing = true)))

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun valuesInGerman() = screen("Setup_values_german", VARIABLES.copy(isValueHidden = true))

    @Test
    @Config(qualifiers = WIDE)
    fun valuesOnATablet() = screen("Setup_values_wide", VARIABLES.copy(content = VALUES.copy(isBusy = true)))

    @Test
    @Config(fontScale = 2f)
    fun valuesInALargeFont() = screen("Setup_values_large_font", VARIABLES)

    @Test
    fun noPanel() = screen("Setup_noPanel", SetupState(Step.PANEL, Content.Choices(emptyList()), isBackPossible = true))

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun charts() = screen("Setup_charts_dark", PANELS.copy(hasCharts = true))

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun noChart() =
        screen("Setup_noChart_german", SetupState(Step.PANEL, Content.Choices(emptyList()), hasCharts = true))

    @Test
    fun signedOut() = screen("Setup_signedOut", DASHBOARDS.copy(content = Content.Failed(StackError.SignedOut)))

    private fun screen(
        name: String,
        state: SetupState,
    ) = picture(name) {
        WidgetSetupScreen(state = state, lookup = VariableLookup.None, actions = WidgetSetupActions())
    }
}
