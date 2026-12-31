package org.dr460nf1r3.dragoneye.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ErrorKindTest {
    private val outages =
        listOf(
            StackError.Unreachable,
            StackError.NoNetwork(NetworkState.SIGN_IN_PAGE),
            StackError.Server(502, null),
            StackError.Server(503, null),
            StackError.Server(504, null),
        )
    private val hiding = listOf(StackError.SignedOut, StackError.Forbidden(null), StackError.NotFound)
    private val others =
        listOf(
            StackError.AnswerLost,
            StackError.AlreadyRequested,
            StackError.LocalNetworkBlocked,
            StackError.UntrustedCertificate,
            StackError.RedirectedToLogin("login.example"),
            StackError.Server(500, null),
            StackError.QueryFailed("parse error"),
            StackError.StorageFailed,
            StackError.AnswerTooLarge,
            StackError.Malformed("no fields"),
        )

    @Test
    fun `an outage can end without an action of the user`() {
        assertEquals(outages, (outages + hiding + others).filter { it.isOutage })
    }

    @Test
    fun `only an unknown user and a missing right or object hide the value before`() {
        assertEquals(hiding, (outages + hiding + others).filter { it.isRefusal })
    }

    /** The refresh in the background goes on after these errors, so a server with a problem gets no more load. */
    @Test
    fun `only a problem of one request leaves the others a chance`() {
        val bad = listOf(StackError.Server(400, null), StackError.Server(429, null))
        val expected =
            listOf(
                StackError.Forbidden(null),
                StackError.NotFound,
                StackError.AlreadyRequested,
                StackError.QueryFailed("parse error"),
                StackError.AnswerTooLarge,
                StackError.Malformed("no fields"),
                StackError.Server(400, null),
            )

        assertEquals(expected, (outages + hiding + others + bad).filter { it.isOfOneRequest })
    }
}
