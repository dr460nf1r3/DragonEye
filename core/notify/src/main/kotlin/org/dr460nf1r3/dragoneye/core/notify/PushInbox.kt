package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import java.time.Clock

private const val CONFLICT = 409

/** Gives the endpoints of the push services to the relays, and their messages to the [queue]. */
public class PushInbox(
    profiles: ProfileStore,
    private val store: NotificationStore,
    private val registry: DeviceRegistry,
    private val queue: RefreshQueue,
    private val clock: Clock,
    private val logger: Logger,
) : PushEvents {
    private val users = PushUsers(profiles, store)

    override suspend fun onEndpoint(
        profile: ProfileId?,
        endpoint: PushEndpoint,
    ) {
        users.withWay(endpoint.way, profile).forEach { user -> user.state.device?.let { give(user, it, endpoint) } }
    }

    override suspend fun onProblem(
        profile: ProfileId?,
        way: PushWay,
        problem: PushProblem,
    ) {
        users.withWay(way, profile).forEach { users.fail(it.profile.id, problem) }
    }

    override suspend fun onMessage(text: String) {
        val message = PushMessage.parse(text)
        if (message == null) {
            logger.warn("A push message is not from a relay")
        } else {
            val user = users.all().find { it.state.device == message.device }
            if (user != null) queue.refresh(user.profile.id, message.scope)
        }
    }

    override suspend fun onMessagesLost(way: PushWay) {
        users.withWay(way, profile = null).forEach { queue.refresh(it.profile.id, RefreshScope.Everything()) }
    }

    private suspend fun give(
        user: PushUser,
        device: DeviceId,
        endpoint: PushEndpoint,
    ) {
        val (profile, state) = user
        val registration = DeviceRegistration(endpoint, state.matchers)
        val first = registry.register(profile, device, registration)
        val answer = if (first.isConflict()) registerAsNew(profile, registration) else first
        when (answer) {
            is Outcome.Success -> {
                store.updateState(profile.id) {
                    it.copy(registeredAt = clock.instant(), problem = null, refusal = null)
                }
            }

            is Outcome.Failure -> {
                explain(profile, answer.error)
            }
        }
    }

    // The state gets the ID first, because a device that only the relay knows would get messages for nobody.
    private suspend fun registerAsNew(
        profile: Profile,
        registration: DeviceRegistration,
    ): Outcome<Unit> {
        val device = DeviceId.random()
        return store.updateState(profile.id) { it.copy(device = device) }.then {
            registry.register(profile, device, registration)
        }
    }

    // The error is the same for a wrong token and for too many devices, but only a good token gets the offer.
    private suspend fun explain(
        profile: Profile,
        error: StackError,
    ) {
        if (error is StackError.Forbidden && registry.offer(profile) is Outcome.Success) {
            users.fail(profile.id, PushProblem.TOO_MANY_DEVICES, error.reason)
        } else {
            users.fail(profile.id, error.toPushProblem())
        }
    }
}

private fun Outcome<Unit>.isConflict() = ((this as? Outcome.Failure)?.error as? StackError.Server)?.status == CONFLICT
