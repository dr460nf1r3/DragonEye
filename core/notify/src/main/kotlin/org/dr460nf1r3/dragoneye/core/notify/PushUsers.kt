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
        refusal: String? = null,
    ) {
        store.updateState(profile) { it.copy(problem = problem, refusal = refusal) }
    }
}

private const val TOO_MANY_REQUESTS = 429
private const val ERROR_OF_SERVER = 500

/** Most errors with an answer need the user or the operator, and only the others can go away by themselves. */
internal fun StackError.toPushProblem(): PushProblem =
    when (this) {
        StackError.Unreachable,
        is StackError.NoNetwork,
        StackError.AnswerLost,
        StackError.LocalNetworkBlocked,
        -> PushProblem.RELAY_UNREACHABLE

        is StackError.Server -> if (isTemporary(status)) PushProblem.RELAY_BUSY else PushProblem.RELAY_REFUSED

        StackError.AlreadyRequested,
        StackError.UntrustedCertificate,
        StackError.SignedOut,
        is StackError.RedirectedToLogin,
        is StackError.Forbidden,
        StackError.NotFound,
        is StackError.NoResult,
        StackError.StorageFailed,
        StackError.AnswerTooLarge,
        is StackError.Malformed,
        -> PushProblem.RELAY_REFUSED
    }

private fun isTemporary(status: Int) = status == TOO_MANY_REQUESTS || status >= ERROR_OF_SERVER
