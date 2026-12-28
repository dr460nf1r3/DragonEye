package org.dr460nf1r3.dragoneye.wear.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.TimeSource
import androidx.wear.compose.material3.TimeText
import androidx.wear.compose.material3.TimeTextDefaults
import androidx.wear.compose.material3.curvedText
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.dr460nf1r3.dragoneye.testing.screens.WATCH_CLOCK
import org.dr460nf1r3.dragoneye.testing.screens.watchPicture
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTheme

/** The largest font size in the settings of Wear OS. */
internal const val LARGEST = 1.24f

/** Shows the content between the other parts of the app. */
internal fun appPicture(
    name: String,
    haptics: HapticFeedback = FeltHaptics(),
    isAtEnd: Boolean = false,
    hasClock: Boolean = !isAtEnd,
    content: @Composable () -> Unit,
) = watchPicture(name, isAtEnd, hasClock) {
    CompositionLocalProvider(LocalHapticFeedback provides haptics) { WatchFrame(content) }
}

/** The parts of the app around a screen, with a clock that stands still. */
@Composable
internal fun WatchFrame(content: @Composable () -> Unit) {
    WatchTheme {
        AppScaffold(timeText = { VisibleClock() }) { content() }
    }
}

// The library hides its clock from TalkBack, and the check of the picture then cannot find it.
@Composable
private fun VisibleClock() {
    val style = TimeTextDefaults.timeTextStyle()
    TimeText(timeSource = NoonOnTheWatch) { time -> curvedText(time, style = style) }
}

private object NoonOnTheWatch : TimeSource {
    @Composable
    override fun currentTime() = WATCH_CLOCK
}
