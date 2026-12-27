package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The name that other people see. It is the login if the server does not know another name. */
public val UserIdentity.shownName: String
    get() = displayName?.ifBlank { null } ?: login

/** The [shownName] of the user, for example as the creator of a silence. A profile without a login is `SignedOut`. */
public suspend fun Sessions.userName(profile: ProfileId): Outcome<String> =
    when (val state = state(profile).first()) {
        is SessionState.SignedIn -> Outcome.Success(state.user.shownName)
        SessionState.SignedOut -> Outcome.Failure(StackError.SignedOut)
    }
