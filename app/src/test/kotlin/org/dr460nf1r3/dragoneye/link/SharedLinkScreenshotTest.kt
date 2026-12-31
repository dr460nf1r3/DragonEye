package org.dr460nf1r3.dragoneye.link

import org.dr460nf1r3.dragoneye.core.dashboard.links.SharedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.OneDashboard
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SharedLinkScreenshotTest {
    private val several =
        SharedLink.ToDashboard(
            profiles =
                listOf("Office", "Office as a guest").map { SAMPLE_PROFILE.copy(id = ProfileId(it), name = it) },
            dashboard = OneDashboard("nodes", DashboardStart()),
            panel = PanelKey("2"),
        )

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h320dp-night-xhdpi")
    fun `several profiles`() = capture("SharedLink_profiles", several)

    @Test
    @Config(qualifiers = "w400dp-h320dp-notnight-xhdpi")
    fun `no profile`() = capture("SharedLink_no_profile_light", SharedLink.OtherServer)

    @Test
    @Config(qualifiers = "de-w400dp-h640dp-night-xhdpi", fontScale = 2f)
    fun `no profile in German with a large font`() =
        capture("SharedLink_no_profile_german_large_font", SharedLink.OtherServer)

    @Test
    @Config(qualifiers = "w400dp-h320dp-night-xhdpi")
    fun `a short link`() = capture("SharedLink_short_dark", SharedLink.Short)

    private fun capture(
        name: String,
        link: SharedLink,
    ) = picture(name) { SharedLinkPage(link = link, onOpen = { _, _ -> }, onAddProfile = {}, onClose = {}) }
}
