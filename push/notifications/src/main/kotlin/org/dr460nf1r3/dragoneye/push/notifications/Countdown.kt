package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Notification
import androidx.core.app.NotificationCompat
import java.time.Duration
import java.time.Instant

/** Null if the notification does not count down. */
internal val Notification.countdownEnd: Instant?
    get() = Instant.ofEpochMilli(`when`).takeIf { extras.getBoolean(NotificationCompat.EXTRA_CHRONOMETER_COUNT_DOWN) }

/** Android draws each second and removes the notification at the [end], so the app does no work. */
internal fun NotificationCompat.Builder.countDownTo(
    end: Instant,
    now: Instant,
): NotificationCompat.Builder =
    setWhen(end.toEpochMilli())
        .setShowWhen(true)
        .setUsesChronometer(true)
        .setChronometerCountDown(true)
        .setTimeoutAfter(Duration.between(now, end).toMillis().coerceAtLeast(1))

/** For a result that is not about the time. It is not a Live Update any more, because nothing goes on. */
internal fun NotificationCompat.Builder.withoutCountdown(): NotificationCompat.Builder =
    setShowWhen(false)
        .setUsesChronometer(false)
        .setChronometerCountDown(false)
        .setOngoing(false)
        .setRequestPromotedOngoing(false)
