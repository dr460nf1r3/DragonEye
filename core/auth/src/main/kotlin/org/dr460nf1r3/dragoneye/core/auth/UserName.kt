package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The name that other people see. It is the login if the server does not know another name. */
public val UserIdentity.shownName: String
    get() = displayName?.ifBlank { null } ?: login

/**
 * Tells two users of one server apart, because they can have the same [shownName]. Null without a login that the phone
 * can read.
 */
public fun Sessions.login(profile: ProfileId): Flow<String?> =
    state(profile).map { state ->
        when (state) {
            is SessionState.SignedIn -> state.user.login
            SessionState.SignedOut, SessionState.Unreadable -> null
        }
    }

/** The [login] at this moment. */
public suspend fun Sessions.loginName(profile: ProfileId): String? = login(profile).first()

/** The [shownName] of the user, for example as the creator of a silence. A profile without a login is `SignedOut`. */
public suspend fun Sessions.userName(profile: ProfileId): Outcome<String> =
    when (val state = state(profile).first()) {
        is SessionState.SignedIn -> Outcome.Success(state.user.shownName)
        SessionState.SignedOut -> Outcome.Failure(StackError.SignedOut)
        SessionState.Unreadable -> Outcome.Failure(StackError.StorageFailed)
    }
