package org.dr460nf1r3.dragoneye.core.ui.time

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalWithComputedDefaultOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.time.Clock
import java.time.ZoneId

/** The time and the settings of the phone that change the text of a time but not the configuration of the app. */
@Immutable
internal data class DeviceClock(
    val zone: ZoneId,
    val is24Hour: Boolean,
    val source: Clock = Clock.systemUTC(),
    /** The changes of the time or the settings since the app is open. A new time alone does not change the rest. */
    val changes: Int = 0,
)

/** The theme provides the value that follows the settings. */
internal val LocalDeviceClock: ProvidableCompositionLocal<DeviceClock> =
    compositionLocalWithComputedDefaultOf { LocalContext.currentValue.clock() }

/** The time zone of the phone. The text that uses it changes with the zone, also while the app is open. */
@Composable
@ReadOnlyComposable
public fun deviceZone(): ZoneId = LocalDeviceClock.current.zone

@Composable
internal fun rememberDeviceClock(): DeviceClock {
    val context = LocalContext.current
    var clock by remember(context) { mutableStateOf(context.clock()) }
    DisposableEffect(context) {
        val receiver = ClockReceiver { clock = context.clock().copy(changes = clock.changes + 1) }
        context.registerReceiver(receiver, ClockReceiver.CHANGES, Context.RECEIVER_NOT_EXPORTED)
        clock = context.clock()
        onDispose { context.unregisterReceiver(receiver) }
    }
    return clock
}

private fun Context.clock() = DeviceClock(ZoneId.systemDefault(), DateFormat.is24HourFormat(this))
