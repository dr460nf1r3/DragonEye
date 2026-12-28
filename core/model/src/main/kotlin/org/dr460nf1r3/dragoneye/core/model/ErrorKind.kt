package org.dr460nf1r3.dragoneye.core.model

// A reverse proxy gives these states when it runs and the service behind it does not.
private val GATEWAY_ERRORS = 502..504

/** True if the stack does not run or the phone has no connection, so the same request can work later. */
public val StackError.isOutage: Boolean
    get() {
        val isStackDown = this is StackError.Server && status in GATEWAY_ERRORS
        return isStackDown || this == StackError.Unreachable || this is StackError.NoNetwork
    }

/** True if no user is known, or if this user must not see the data. An earlier value of it must not be shown then. */
public val StackError.isRefusal: Boolean
    get() = this == StackError.SignedOut || this is StackError.Forbidden || this == StackError.NotFound
