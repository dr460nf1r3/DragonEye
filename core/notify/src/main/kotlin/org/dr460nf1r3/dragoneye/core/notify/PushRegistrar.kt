package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/**
 * Keeps each profile with a relay registered at one push service. [PushInbox] then gets the endpoint. The app needs
 * only one registrar, because two at the same time could register a profile two times.
 */
public class PushRegistrar(
    profiles: ProfileStore,
    private val store: NotificationStore,
    private val registry: DeviceRegistry,
    private val transports: Set<PushTransport>,
) {
    private val users = PushUsers(profiles, store)
    private val turn = Mutex()

    /**
     * The app calls it at its start, once a day and after a change of a profile or of its [PushChoice]. It is safe to
     * call it without a change.
     */
    public suspend fun sync(): Unit = turn.withLock { users.all().forEach { sync(it) } }

    /** Call it before the sign-out and before a delete of the [profile], because it needs the token of the relay. */
    public suspend fun leave(profile: Profile): Unit = turn.withLock { end(users.read(profile)) }

    private suspend fun sync(user: PushUser) {
        val (profile, state) = user
        val isWanted = profile.relayUrl != null && state.choice != PushChoice.OFF
        if (!isWanted || state.relayUrl != profile.relayUrl) end(user)
        if (isWanted) {
            when (val offer = registry.offer(profile)) {
                is Outcome.Success -> register(users.read(profile), offer.value)
                is Outcome.Failure -> users.fail(profile.id, offer.error.toPushProblem())
            }
        }
    }

    private suspend fun register(
        user: PushUser,
        offer: PushOffer,
    ) {
        val (profile, state) = user
        val transport = transportFor(state.choice, offer)
        if (state.way != transport?.way) transportOf(state.way)?.unregister(profile.id)
        store.updateState(profile.id) { old ->
            old.copy(
                device = old.device ?: DeviceId.random(),
                relayUrl = profile.relayUrl,
                way = transport?.way,
                registeredAt = old.registeredAt.takeIf { old.way == transport?.way },
                problem = PushProblem.NOT_AVAILABLE.takeIf { transport == null },
            )
        }
        transport?.register(profile.id, offer)
    }

    private suspend fun transportFor(
        choice: PushChoice,
        offer: PushOffer,
    ): PushTransport? =
        choice.ways
            .filter { it != PushWay.FCM || offer.fcm != null }
            .mapNotNull(::transportOf)
            .firstOrNull { it.isAvailable(offer) }

    private fun transportOf(way: PushWay?) = transports.find { it.way == way }

    private suspend fun end(user: PushUser) {
        val (profile, state) = user
        if (state.device != null) {
            if (state.relayUrl == profile.relayUrl) registry.remove(profile, state.device)
            transportOf(state.way)?.unregister(profile.id)
            store.updateState(profile.id, ProfileNotifications::withoutDevice)
        }
    }
}
