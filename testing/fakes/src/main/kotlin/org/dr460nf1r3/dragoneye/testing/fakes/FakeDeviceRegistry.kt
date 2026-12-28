package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistration
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistry
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushOffer

/** Keeps the devices of all relays in memory. */
class FakeDeviceRegistry(
    var offer: PushOffer = PushOffer(vapidKey = "key"),
    /** Each call fails with this error while it is not null. */
    var error: StackError? = null,
) : DeviceRegistry {
    /** The relay refuses these devices, because they belong to another user. */
    val foreign = mutableSetOf<DeviceId>()

    /** Only a registration fails with it while it is not null. */
    var refusal: StackError? = null
    val registrations = mutableMapOf<DeviceId, DeviceRegistration>()
    val devices: Map<DeviceId, PushEndpoint>
        get() = registrations.mapValues { (_, registration) -> registration.endpoint }

    override suspend fun offer(profile: Profile): Outcome<PushOffer> = errorFor(profile).orElse { offer }

    override suspend fun register(
        profile: Profile,
        device: DeviceId,
        registration: DeviceRegistration,
    ): Outcome<Unit> {
        val conflict = StackError.Server(status = 409, message = null).takeIf { device in foreign }
        return (errorFor(profile) ?: refusal ?: conflict).orElse { registrations[device] = registration }
    }

    override suspend fun remove(
        profile: Profile,
        device: DeviceId,
    ): Outcome<Unit> =
        errorFor(profile).orElse {
            registrations -= device
        }

    private fun errorFor(profile: Profile) = error ?: StackError.NotFound.takeIf { profile.relayUrl == null }
}
