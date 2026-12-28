package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The profiles together with the state of their notifications. */
internal class PushUsers(
    private val profiles: ProfileStore,
    private val store: NotificationStore,
) {
    suspend fun all(): List<PushUser> = profiles.profiles.first().map { read(it) }

    /** Each user of the [way] if the [profile] is null. */
    suspend fun withWay(
        way: PushWay,
        profile: ProfileId?,
    ): List<PushUser> = all().filter { it.state.way == way && (profile == null || it.profile.id == profile) }

    suspend fun read(profile: Profile): PushUser = PushUser(profile, store.state(profile.id).first())

    suspend fun fail(
        profile: ProfileId,
        problem: PushProblem,
    ) {
        store.updateState(profile) { it.copy(problem = problem) }
    }
}

private val WITHOUT_ANSWER = setOf(StackError.Unreachable, StackError.AnswerLost, StackError.LocalNetworkBlocked)

/** Each error with an answer needs the user or the operator, and only the others can go away by themselves. */
internal fun StackError.toPushProblem(): PushProblem {
    val isWithoutAnswer = this in WITHOUT_ANSWER || this is StackError.NoNetwork
    return if (isWithoutAnswer) PushProblem.RELAY_UNREACHABLE else PushProblem.RELAY_REFUSED
}
