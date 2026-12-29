package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.runningFold
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The name that other people see. It is the login if the server does not know another name. */
public val UserIdentity.shownName: String
    get() = displayName?.ifBlank { null } ?: login

/**
 * Tells two users of one server apart, because they can have the same [shownName]. Null without a login. A login that
 * the phone cannot read at the moment is still the last one, or null if there was none yet.
 */
public fun Sessions.loginNames(profile: ProfileId): Flow<String?> =
    state(profile)
        .runningFold(null, ::nextLogin)
        .drop(1)
        .distinctUntilChanged()

private fun nextLogin(
    last: String?,
    state: SessionState,
): String? =
    when (state) {
        is SessionState.SignedIn -> state.user.login
        SessionState.SignedOut -> null
        SessionState.Unreadable -> last
    }

public suspend fun Sessions.loginName(profile: ProfileId): String? = loginNames(profile).first()

/** The [shownName] of the user, for example as the creator of a silence. A profile without a login is `SignedOut`. */
public suspend fun Sessions.userName(profile: ProfileId): Outcome<String> =
    when (val state = state(profile).first()) {
        is SessionState.SignedIn -> Outcome.Success(state.user.shownName)
        SessionState.SignedOut -> Outcome.Failure(StackError.SignedOut)
        SessionState.Unreadable -> Outcome.Failure(StackError.StorageFailed)
    }
