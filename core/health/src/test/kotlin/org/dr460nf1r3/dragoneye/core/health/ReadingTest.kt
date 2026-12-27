package org.dr460nf1r3.dragoneye.core.health

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test

class ReadingTest {
    /** A role with fewer rights sees that the part is not permitted, and not that the stack is broken. */
    @Test
    fun `a missing right is not a failure`() {
        assertEquals(
            Reading.NotPermitted("Needs Editor"),
            Outcome.Failure(StackError.Forbidden("Needs Editor")).toReading(),
        )
        assertEquals(Reading.Failed(StackError.NotFound), Outcome.Failure(StackError.NotFound).toReading())
        assertEquals(Reading.Known(1), Outcome.Success(1).toReading())
    }
}
