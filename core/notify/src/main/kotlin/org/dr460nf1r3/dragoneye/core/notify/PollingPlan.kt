package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.model.Profile
import java.time.Duration

/** WorkManager does not repeat work more often than this. */
public const val MINIMUM_POLLING_MINUTES: Int = 15

/** The minutes that the user can choose. */
public val POLLING_PERIODS: List<Int> = listOf(MINIMUM_POLLING_MINUTES, 30, 60)

/** Null if the profile must not poll. With a relay the push is faster and needs less energy. */
public fun Profile.pollingPeriod(state: ProfileNotifications): Duration? =
    if (relayUrl != null || alertmanagerUid == null || state.choice == PushChoice.OFF) {
        null
    } else {
        Duration.ofMinutes(state.pollingMinutes.coerceAtLeast(MINIMUM_POLLING_MINUTES).toLong())
    }
