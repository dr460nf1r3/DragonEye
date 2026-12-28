package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.model.StackError

// A reverse proxy gives these states when it runs and the service behind it does not.
private val GATEWAY_ERRORS = 502..504

/** True if the error is not about one query, so the user must see it once and not a dashboard without data. */
public val StackError.isStackWide: Boolean
    get() =
        when (this) {
            StackError.Unreachable,
            StackError.LocalNetworkBlocked,
            StackError.UntrustedCertificate,
            StackError.SignedOut,
            StackError.StorageFailed,
            is StackError.RedirectedToLogin,
            -> true

            StackError.NotFound,
            is StackError.Forbidden,
            is StackError.Server,
            is StackError.QueryFailed,
            is StackError.TransformationFailed,
            is StackError.TooManyRows,
            is StackError.Malformed,
            -> false
        }

/**
 * True if the stack does not run or the device has no connection. The user can correct the other errors, for example
 * with a new login, so a snapshot must not hide them.
 */
public val StackError.isOutage: Boolean
    get() {
        val isStackDown = this is StackError.Server && status in GATEWAY_ERRORS
        return isStackDown || this == StackError.Unreachable
    }
