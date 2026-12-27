package org.dr460nf1r3.dragoneye.push

import kotlinx.coroutines.CompletableDeferred
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistry
import org.dr460nf1r3.dragoneye.core.notify.PushOffer
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceRegistry

/** Counts the offers, because each registration begins with one. */
internal class StoppableRelay(
    private val registry: FakeDeviceRegistry = FakeDeviceRegistry(),
) : DeviceRegistry by registry {
    /** Null if the relay answers at once. */
    var answer: CompletableDeferred<Unit>? = null
    var offers = 0
    val removed = mutableListOf<DeviceId>()

    override suspend fun offer(profile: Profile): Outcome<PushOffer> {
        offers++
        answer?.await()
        return registry.offer(profile)
    }

    override suspend fun remove(
        profile: Profile,
        device: DeviceId,
    ): Outcome<Unit> {
        answer?.await()
        removed += device
        return registry.remove(profile, device)
    }
}
