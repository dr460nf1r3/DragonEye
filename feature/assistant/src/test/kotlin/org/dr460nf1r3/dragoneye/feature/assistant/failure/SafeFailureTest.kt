package org.dr460nf1r3.dragoneye.feature.assistant.failure

import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiKey
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.feature.assistant.SAMPLE_KEY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SafeFailureTest {
    @Test
    fun `no failure repeats the key`() {
        failures(message = "The key $SAMPLE_KEY is wrong").forEach { failure ->
            assertFalse("$failure", SAMPLE_KEY in failure.without(ApiKey(SAMPLE_KEY)).toString())
        }
    }

    @Test
    fun `a message without the key stays`() {
        val failure = ModelFailure.NotFound("No such model")

        assertEquals(failure, failure.without(ApiKey(SAMPLE_KEY)))
        assertEquals(failure, failure.without(ApiKey("")))
        assertEquals(failure, failure.without(key = null))
    }
}
