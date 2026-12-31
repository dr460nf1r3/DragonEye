package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test

private val ERRORS =
    listOf(
        StackError.Unreachable,
        StackError.NoNetwork(NetworkState.NONE),
        StackError.LocalNetworkBlocked,
        StackError.UntrustedCertificate,
        StackError.SignedOut,
        StackError.StorageFailed,
        StackError.RedirectedToLogin("login.example"),
        StackError.NotFound,
        StackError.Forbidden(null),
        StackError.Server(500, null),
        StackError.Server(502, null),
        StackError.Server(504, null),
        StackError.QueryFailed("parse error"),
        StackError.TransformationFailed("reduce", null),
        StackError.TooManyRows(5),
        StackError.AlreadyRequested,
        StackError.AnswerTooLarge,
        StackError.Malformed("no fields"),
        StackError.ValueRefused(setOf("job")),
    )

class ErrorScopeTest {
    @Test
    fun `an error of the login or the connection is for the whole stack`() {
        val expected =
            listOf(
                StackError.Unreachable,
                StackError.NoNetwork(NetworkState.NONE),
                StackError.LocalNetworkBlocked,
                StackError.UntrustedCertificate,
                StackError.SignedOut,
                StackError.StorageFailed,
                StackError.RedirectedToLogin("login.example"),
            )
        assertEquals(expected, ERRORS.filter { it.isStackWide })
    }
}
