package org.dr460nf1r3.dragoneye.feature.health.stack

import androidx.compose.runtime.Composable
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealth
import org.dr460nf1r3.dragoneye.core.health.Reading
import org.dr460nf1r3.dragoneye.core.health.StackHealth
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.feed.FeedState
import org.dr460nf1r3.dragoneye.feature.health.HEALTHY
import org.dr460nf1r3.dragoneye.feature.health.NOW
import org.dr460nf1r3.dragoneye.feature.health.PROBLEMS
import org.dr460nf1r3.dragoneye.feature.health.allAre
import org.dr460nf1r3.dragoneye.feature.health.loaded
import org.dr460nf1r3.dragoneye.feature.health.refused
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset

// Higher than a phone, so a picture has all cards.
private const val TALL = "w400dp-h1800dp-notnight-xhdpi"
private const val TALL_DARK = "w400dp-h1800dp-night-xhdpi"
private const val TALLEST = "w400dp-h3000dp-notnight-xhdpi"
private const val WIDE = "w900dp-h1100dp-notnight-xhdpi"

// A problem needs more space than a value.
private const val PROBLEMS_TALL = "w400dp-h2100dp-notnight-xhdpi"
private const val PROBLEMS_TALL_DARK = "w400dp-h2100dp-night-xhdpi"
private const val PROBLEMS_TALLEST = "w400dp-h3500dp-notnight-xhdpi"
private const val PROBLEMS_WIDE = "w900dp-h1400dp-notnight-xhdpi"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = TALL)
class StackHealthScreenScreenshotTest {
    private val withoutRelay = HEALTHY.copy(relay = Reading.NotConfigured)
    private val viewer = refused("Permission denied")

    @Test
    fun healthy() = screen("Healthy", HEALTHY)

    @Test
    @Config(qualifiers = TALL_DARK)
    fun healthyDark() = screen("Healthy_dark", HEALTHY)

    @Test
    @Config(qualifiers = TALLEST, fontScale = 2f)
    fun healthyLargeFont() = screen("Healthy_large_font", HEALTHY)

    @Test
    @Config(qualifiers = WIDE)
    fun healthyWide() = screen("Healthy_wide", HEALTHY)

    @Test
    @Config(qualifiers = PROBLEMS_TALL)
    fun problems() = screen("Problems", PROBLEMS)

    @Test
    @Config(qualifiers = PROBLEMS_TALL_DARK)
    fun problemsDark() = screen("Problems_dark", PROBLEMS)

    @Test
    @Config(qualifiers = PROBLEMS_TALLEST, fontScale = 2f)
    fun problemsLargeFont() = screen("Problems_large_font", PROBLEMS)

    @Test
    @Config(qualifiers = PROBLEMS_WIDE)
    fun problemsWide() = screen("Problems_wide", PROBLEMS)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun targetDown() {
        val targets = Reading.Known(PrometheusHealth.Share(failed = 1, total = 5))
        screen("Target_down", HEALTHY.copy(prometheus = HEALTHY.prometheus.copy(targets = targets)))
    }

    @Test
    fun viewer() = screen("Viewer", viewer)

    @Test
    @Config(qualifiers = TALL_DARK)
    fun viewerDark() = screen("Viewer_dark", viewer)

    @Test
    @Config(qualifiers = TALLEST, fontScale = 2f)
    fun viewerLargeFont() = screen("Viewer_large_font", viewer)

    @Test
    fun noRelay() = screen("No_relay", withoutRelay)

    @Test
    @Config(qualifiers = TALL_DARK)
    fun noRelayDark() = screen("No_relay_dark", withoutRelay)

    @Test
    fun errors() {
        val signedOut = allAre(Reading.Failed(StackError.SignedOut))
        val prometheus = HEALTHY.prometheus.copy(storage = Reading.Failed(StackError.Unreachable))
        val alertmanager = HEALTHY.alertmanager.copy(metrics = allAre(Reading.NotAvailable).alertmanager.metrics)
        val relay = Reading.NotAvailable
        screen("Errors", signedOut.copy(prometheus = prometheus, alertmanager = alertmanager, relay = relay))
    }

    @Test
    fun noProfile() = picture("No_profile") { Screen(FeedState.NoProfile) }

    private fun screen(
        name: String,
        health: StackHealth,
    ) = picture(name) { Screen(loaded(health)) }
}

@Composable
private fun Screen(state: FeedState<ProfileHealth>) {
    AtTime(NOW) { StackHealthScreen(state = state, zone = ZoneOffset.UTC, actions = StackHealthActions()) }
}
