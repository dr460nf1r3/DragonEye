package org.dr460nf1r3.dragoneye.wear.tile

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.PhoneLink
import org.dr460nf1r3.dragoneye.core.wear.WatchRequest
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

// The system waits for the tile. If the phone needs longer, its item updates the tile again.
private val LIMIT = 2.seconds

/** The watch keeps the data, so this only asks the phone if there is no item. It waits for the end of a failed read. */
internal suspend fun PhoneLink.glanceAt(now: () -> Instant): Glance {
    val kept = data.first()
    return (if (kept.isNothing) newerThan(kept) else kept).toGlance(now())
}

private suspend fun PhoneLink.newerThan(kept: PhoneData): PhoneData =
    withTimeoutOrNull(LIMIT) { waitForItem(isAsking = kept == PhoneData.Missing) } ?: kept

private suspend fun PhoneLink.waitForItem(isAsking: Boolean): PhoneData =
    coroutineScope {
        val request = launch { if (isAsking) send(WatchRequest.Refresh()) }
        data.first { !it.isNothing }.also { request.cancel() }
    }

private val PhoneData.isNothing: Boolean get() = this == PhoneData.Missing || this == PhoneData.Unreadable
