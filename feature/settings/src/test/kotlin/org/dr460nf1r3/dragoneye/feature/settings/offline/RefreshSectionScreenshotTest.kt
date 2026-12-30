package org.dr460nf1r3.dragoneye.feature.settings.offline

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Surface
import org.dr460nf1r3.dragoneye.core.kept.ProfileOffline
import org.dr460nf1r3.dragoneye.core.kept.RefreshInterval
import org.dr460nf1r3.dragoneye.core.kept.RefreshRun
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenColumn
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration
import java.time.Instant

private const val SHORT = "w400dp-h460dp-notnight-xhdpi"
private const val SHORT_DARK = "w400dp-h460dp-night-xhdpi"
private const val LARGE = "w400dp-h860dp-notnight-xhdpi"
private const val SHEET = "w400dp-h720dp-notnight-xhdpi"
private val NOW = Instant.parse("2026-12-28T12:00:00Z")

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RefreshSectionScreenshotTest {
    private val each =
        ProfileOffline(
            interval = RefreshInterval.HOUR,
            hasStars = true,
            lastRun = RefreshRun(NOW - Duration.ofMinutes(25), RefreshRun.End.COMPLETE, dashboards = 3),
        )
    private val early = each.copy(lastRun = RefreshRun(NOW, RefreshRun.End.UNREACHABLE, dashboards = 1))

    @Test
    @DocumentationImage
    @Config(qualifiers = SHORT_DARK)
    fun hourly() = section("Refresh_on", each)

    @Test
    @Config(qualifiers = GERMAN + SHORT_DARK)
    fun `ended early`() = section("Refresh_early_german_dark", early)

    @Test
    @Config(qualifiers = LARGE, fontScale = 2f)
    fun `large font`() = section("Refresh_large_font", early)

    @Test
    @Config(qualifiers = "w400dp-h200dp-notnight-xhdpi")
    fun off() = section("Refresh_off", ProfileOffline())

    @Test
    @Config(qualifiers = "w400dp-h240dp-notnight-xhdpi")
    fun `not possible`() = section("Refresh_impossible", each, isPossible = false)

    @Test
    @Config(qualifiers = SHORT)
    fun `without a star`() = section("Refresh_no_star", each.copy(hasStars = false))

    @Test
    @Config(qualifiers = SHEET)
    fun intervals() = sheet("Refresh_intervals")

    @Test
    @Config(qualifiers = "w400dp-h720dp-night-xhdpi")
    fun `intervals at night`() = sheet("Refresh_intervals_dark")

    @Test
    @Config(qualifiers = GERMAN + "w400dp-h1300dp-notnight-xhdpi", fontScale = 2f)
    fun `intervals in German with a large font`() = sheet("Refresh_intervals_german_large_font")

    private fun sheet(name: String) =
        picture(name) { Surface { IntervalChoices(chosen = RefreshInterval.SIX_HOURS, onChoose = {}, onClose = {}) } }

    private fun section(
        name: String,
        choices: ProfileOffline,
        isPossible: Boolean = true,
    ) = picture(name) {
        AtTime(NOW) {
            Surface {
                ScreenColumn(PaddingValues()) {
                    RefreshSection(BackgroundRefresh(isPossible, choices), onChange = {})
                }
            }
        }
    }
}
