package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import java.time.Clock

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
        when (val answer = registry.register(user.profile, device, endpoint)) {
            is Outcome.Success -> {
                store.updateState(user.profile.id) { it.copy(registeredAt = clock.instant(), problem = null) }
            }

            is Outcome.Failure -> {
                users.fail(user.profile.id, answer.error.toPushProblem())
            }
        }
    }
}
