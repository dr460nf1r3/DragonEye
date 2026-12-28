package org.dr460nf1r3.dragoneye.wear.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.TimeSource
import androidx.wear.compose.material3.TimeText
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.dr460nf1r3.dragoneye.testing.screens.watchPicture
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTheme

/** The largest font size in the settings of Wear OS. */
internal const val LARGEST = 1.24f

/** Shows the content between the other parts of the app. */
internal fun appPicture(
    name: String,
    haptics: HapticFeedback = FeltHaptics(),
    isAtEnd: Boolean = false,
    content: @Composable () -> Unit,
) = watchPicture(name, isAtEnd) {
    CompositionLocalProvider(LocalHapticFeedback provides haptics) {
        WatchTheme {
            AppScaffold(timeText = { TimeText(timeSource = NoonOnTheWatch) }) { content() }
        }
    }
}

private object NoonOnTheWatch : TimeSource {
    @Composable
    override fun currentTime() = "12:00"
}
