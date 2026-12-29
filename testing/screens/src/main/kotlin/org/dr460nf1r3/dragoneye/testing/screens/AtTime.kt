package org.dr460nf1r3.dragoneye.testing.screens

import androidx.compose.runtime.Composable
import org.dr460nf1r3.dragoneye.core.ui.time.WithClock
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** Each age in the [content] is the one at this time. */
@Composable
fun AtTime(
    now: Instant,
    content: @Composable () -> Unit,
) {
    WithClock(Clock.fixed(now, ZoneOffset.UTC), content)
}
