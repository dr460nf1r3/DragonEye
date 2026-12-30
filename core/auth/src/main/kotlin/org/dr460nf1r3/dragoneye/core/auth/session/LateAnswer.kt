package org.dr460nf1r3.dragoneye.core.auth.session

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then

/** The rule of [SessionHttp] for an answer to the [user], when the profile has the user [now]. */
internal fun <T> Outcome<T>.unlessLate(
    user: String?,
    now: Outcome<String?>,
): Outcome<T> =
    now.then { next ->
        val isLate = next != user && (this is Outcome.Success || next != null)
        if (isLate) Outcome.Failure(StackError.SignedOut) else this
    }
