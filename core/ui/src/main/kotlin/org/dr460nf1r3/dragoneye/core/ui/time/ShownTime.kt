package org.dr460nf1r3.dragoneye.core.ui.time

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** The times around the content of a screen, which is from the time [now]. */
@Immutable
public data class ShownTime(
    val now: Instant,
    val zone: ZoneId,
)

/** See [TimeText.nearMoment]. */
@Composable
@ReadOnlyComposable
public fun ShownTime.moment(
    time: Instant,
    smallest: ChronoUnit = ChronoUnit.MINUTES,
): String = timeText(zone).nearMoment(time, now, smallest)

/** See [TimeText.age]. */
@Composable
@ReadOnlyComposable
public fun ShownTime.age(
    time: Instant,
    position: AgePosition,
    smallest: ChronoUnit = ChronoUnit.MINUTES,
): String = timeText(zone).age(time = time, now = now, position = position, smallest = smallest)
