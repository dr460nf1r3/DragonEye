package org.dr460nf1r3.dragoneye.feature.dashboards.link

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.variableview.VariableButton
import org.dr460nf1r3.dragoneye.feature.dashboards.component.ButtonPair
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val ADDRESS = "https://docs.example/runbook?host=web-1&from=now-3h&to=now"
private val POINT =
    PointedValue(
        name = "web-1",
        text = "50%",
        links =
            listOf(
                ResolvedLink("Host", ResolvedLink.Target.OneDashboard("host", DashboardStart())),
                ResolvedLink("Runbook", ResolvedLink.Target.Browser(ADDRESS)),
            ),
    )
private val REFUSED = ResolvedLink("Scan", ResolvedLink.Target.Refused("intent://scan/50%#Intent"))

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class LinkScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun point() = links("Link_point", POINT)

    @Test
    @Config(qualifiers = PHONE_DARK, fontScale = 2f)
    fun pointLargeFont() = links("Link_point_dark_large_font", POINT)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun pointRefused() = links("Link_point_unsafe_german", POINT.copy(links = POINT.links + REFUSED))

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun list() =
        compose.windowPicture("Links_list_dark") {
            LinksSheet(StableList(POINT.links + REFUSED), onOpen = {}, onDismiss = {})
        }

    @Test
    fun buttons() = buttons("Links_buttons")

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK, fontScale = 2f)
    fun buttonsGermanLargeFont() = buttons("Links_buttons_german_dark_large_font")

    // The buttons above the panels, with one link and with several ones, and without variables.
    private fun buttons(name: String) {
        val host = customVariable("host", listOf("web-1:9100"))
        val hosts = StableList(listOf(host, customVariable("job", listOf("node"))))
        compose.windowPicture(name) {
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sectionGap)) {
                ButtonPair(main = { Variables(hosts) }, side = { LinksButton(StableList(POINT.links), onOpen = {}) })
                ButtonPair(main = { Variables(StableList(listOf(host))) }, side = { SingleLink("Runbook") })
                ButtonPair(main = { Variables(hosts) }, side = { SingleLink("What to do if a host does not answer") })
                ButtonPair(main = {}, side = { SingleLink("Runbook") })
            }
        }
    }

    private fun links(
        name: String,
        value: PointedValue,
    ) {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) { PointSheet(value, onOpen = {}, onDismiss = {}) }
        }
        compose.windowPicture(name)
    }
}

@Composable
private fun Variables(variables: StableList<ResolvedVariable>) = VariableButton(variables, onOpen = {})

@Composable
private fun SingleLink(name: String) =
    LinksButton(StableList(listOf(ResolvedLink(name, ResolvedLink.Target.Browser(ADDRESS)))), onOpen = {})
