package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.CompletableDeferred
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.wear.WatchAlerts
import org.dr460nf1r3.dragoneye.core.wear.WatchOutlet

/** Keeps the items as bytes, as the Data Layer does. */
class FakeWatchOutlet(
    var isPaired: Boolean = true,
) : WatchOutlet {
    private val content = mutableMapOf<ProfileId, ByteArray>()

    /** No call does anything while it is true. */
    var isBroken = false

    /** Only a write fails while it is true. */
    var isFull = false

    /** Only a read fails while it is true. */
    var isUnreadable = false

    /** A call waits for it. Null for a fast one. */
    var delay: CompletableDeferred<Unit>? = null

    /** How often the watch got something. */
    var writes = 0
        private set

    /** Google Play services do not even know their watches while it is true. */
    var isSilent = false

    override suspend fun hasWatch(): Boolean? = isPaired.takeUnless { isSilent }

    override suspend fun items(): Map<ProfileId, WatchAlerts?>? =
        content.mapValues { WatchAlerts.decode(it.value) }.takeUnless { isBroken || isUnreadable }

    override suspend fun write(alerts: WatchAlerts): Boolean {
        delay?.await()
        if (isBroken || isFull) return false
        writes++
        content[alerts.profile] = alerts.toBytes()
        return true
    }

    override suspend fun delete(profile: ProfileId): Boolean {
        if (!isBroken) content -= profile
        return !isBroken
    }

    /** What another version of the app wrote, or any other bytes. */
    fun put(
        profile: ProfileId,
        bytes: ByteArray,
    ) {
        content[profile] = bytes
    }

    /** What the watch can read. */
    fun textOf(profile: ProfileId): String = content.getValue(profile).decodeToString()
}
