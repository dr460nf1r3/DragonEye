package org.dr460nf1r3.dragoneye.feature.dashboards.link

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.ui.address.confirmedOpener
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.press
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
    fun chips() {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                LinkChips(StableList(POINT.links.drop(1) + REFUSED), onOpen = {}, contentPadding = PaddingValues())
            }
        }
        compose.windowPicture("Link_chips_unsafe")
    }

    @Test
    fun address() {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                val open = confirmedOpener()
                Button(onClick = { open(ADDRESS) }) { Text("Link") }
            }
        }
        compose.press("Link")
        compose.windowPicture("Link_address")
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
