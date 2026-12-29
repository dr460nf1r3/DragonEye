package org.dr460nf1r3.dragoneye.core.ui.time

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import java.time.Clock
import java.time.Instant
import kotlin.time.Duration.Companion.minutes

/** Gives each age in the [content] the time of the [clock] in place of the time of the phone. */
@Composable
public fun WithClock(
    clock: Clock,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalDeviceClock provides LocalDeviceClock.current.copy(source = clock), content = content)
}

/**
 * Changes each minute, so an age does not stand still while the screen is open. The wait stands still while the phone
 * sleeps and does not follow a change of the time, so it starts again after both.
 */
@Composable
public fun currentMinute(): Instant {
    val device = LocalDeviceClock.current
    val clock = device.source
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var now by remember(clock) { mutableStateOf(clock.instant()) }
    LaunchedEffect(clock, device.changes, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                now = clock.instant()
                delay(1.minutes)
            }
        }
    }
    return now
}
