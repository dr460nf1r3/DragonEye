package org.dr460nf1r3.dragoneye.core.wear

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class PhoneAnswerTest {
    @Test
    fun `an empty answer says that the phone could not write`() {
        val proof = SyncProof(count = 3, writtenAt = Instant.parse("2026-12-27T12:30:05Z"))

        assertEquals(PhoneAnswer.Written(proof), PhoneAnswer.from(proof.toBytes()))
        assertEquals(PhoneAnswer.Failed(code = null), PhoneAnswer.from(ByteArray(0)))
    }
}
