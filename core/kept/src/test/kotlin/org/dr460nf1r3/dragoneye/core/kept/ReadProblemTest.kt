package org.dr460nf1r3.dragoneye.core.kept

import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test

class ReadProblemTest {
    /** The surfaces and the screens must not give two names to one state. */
    @Test
    fun `a stack that does not run is not reachable, and another error of a server is not that`() {
        val gateway = listOf(502, 503, 504).map { StackError.Server(it, null) }
        val outages = gateway + StackError.NoNetwork(NetworkState.NONE)

        assertEquals(setOf(ReadProblem.UNREACHABLE), outages.map { it.toProblem() }.toSet())
        assertEquals(ReadProblem.FAILED, StackError.Server(500, null).toProblem())
    }
}
