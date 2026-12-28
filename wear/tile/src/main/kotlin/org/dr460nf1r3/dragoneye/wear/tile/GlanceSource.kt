package org.dr460nf1r3.dragoneye.wear.tile

import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.PhoneLink
import org.dr460nf1r3.dragoneye.core.wear.WatchRequest
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

// The system waits for the tile. If the phone needs longer, its item updates the tile again.
private val LIMIT = 2.seconds

/** The watch keeps the data, so this needs the phone only if there is no item. */
internal suspend fun PhoneLink.glanceAt(now: () -> Instant): Glance {
    val kept = data.first()
    return (if (kept == PhoneData.Missing) wakePhone() ?: kept else kept).toGlance(now())
}

/** A request starts the app of the phone, which then writes the items of all profiles, also for an unknown one. */
private suspend fun PhoneLink.wakePhone(): PhoneData? =
    withTimeoutOrNull(LIMIT) {
        val request = async { send(WatchRequest.Refresh(ProfileId("any"))) }
        data.first { it != PhoneData.Missing }.also { request.cancel() }
    }
