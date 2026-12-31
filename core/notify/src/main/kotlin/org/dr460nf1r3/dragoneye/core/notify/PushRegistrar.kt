package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.alerts.RelayAccount
import org.dr460nf1r3.dragoneye.core.alerts.RelayAccountSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError

/**
 * Keeps each profile with a relay registered at one push service. [PushInbox] then gets the endpoint. The app needs
 * only one registrar, because two at the same time could register a profile two times.
 */
public class PushRegistrar(
    profiles: ProfileStore,
    private val store: NotificationStore,
    private val registry: DeviceRegistry,
    private val accounts: RelayAccountSource,
    private val transports: Set<PushTransport>,
) {
    private val users = PushUsers(profiles, store)
    private val turn = Mutex()
    private val pauses = MutableStateFlow(0)

    /**
     * The app calls it at its start, once a day and after a change of a profile or of its [PushChoice]. It is safe to
     * call it without a change.
     */
    public suspend fun sync() {
        do {
            pauses.first { it == 0 }
        } while (!syncUnlessPaused())
    }

    private suspend fun syncUnlessPaused(): Boolean =
        turn.withLock { (pauses.value == 0).also { isFree -> if (isFree) users.all().forEach { sync(it) } } }

    /** Call it before the sign-out and before a delete of the [profile], because it needs the token of the relay. */
    public suspend fun leave(profile: Profile) {
        turn.withLock { end(users.read(profile)) }
    }

    /**
     * No [sync] registers the phone while the [work] runs, for example because it deletes the token of the relay. A
     * [sync] of this time follows after it.
     */
    public suspend fun <T> pauseDuring(work: suspend () -> T): T {
        pauses.update { it + 1 }
        return try {
            work()
        } finally {
            pauses.update { it - 1 }
        }
    }

    private suspend fun sync(user: PushUser) {
        val (profile, state) = user
        val isWanted = profile.relayUrl != null && state.choice != PushChoice.OFF
        val end = if (isWanted && state.relayUrl == profile.relayUrl) DONE else end(user)
        if (isWanted && end is Outcome.Success) {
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
        val account = accountOf(user)
        if (state.way != transport?.way) transportOf(state.way)?.unregister(profile.id)
        val saved =
            store.updateState(profile.id) { old ->
                old.copy(
                    device = old.device ?: DeviceId.random(),
                    relayUrl = profile.relayUrl,
                    way = transport?.way,
                    registeredAt = old.registeredAt.takeIf { old.way == transport?.way },
                    problem = PushProblem.NOT_AVAILABLE.takeIf { transport == null },
                    account = account,
                )
            }
        if (saved is Outcome.Success) transport?.register(profile.id, offer)
    }

    // An answer that does not come must not take the limits of the operator away.
    private suspend fun accountOf(user: PushUser): RelayAccount? =
        when (val answer = accounts.account(user.profile)) {
            is Outcome.Success -> answer.value
            is Outcome.Failure -> user.state.account.takeUnless { answer.error == StackError.NotFound }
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

    // If the state cannot be saved, the old device is still there, and the new relay must not get it.
    private suspend fun end(user: PushUser): Outcome<Unit> {
        val (profile, state) = user
        if (state.device == null) return DONE
        if (state.relayUrl == profile.relayUrl) registry.remove(profile, state.device)
        transportOf(state.way)?.unregister(profile.id)
        return store.updateState(profile.id, ProfileNotifications::withoutDevice)
    }

    private companion object {
        val DONE = Outcome.Success(Unit)
    }
}
