package org.dr460nf1r3.dragoneye.core.wear

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class SyncProofTest {
    private val proof = SyncProof(count = 3, writtenAt = Instant.parse("2026-12-27T12:30:05Z"))

    @Test
    fun `the watch reads what the phone wrote`() {
        assertEquals(proof, SyncProof.decode(proof.toBytes()))
    }

    /** The APKs of the phone and of the watch have an update of their own. */
    @Test
    fun `the content of another version is null and no exception`() {
        listOf("", "3", "{}", """{"count":3,"writtenAt":"noon"}""").forEach { text ->
            assertNull(text, SyncProof.decode(text.encodeToByteArray()))
        }
    }
}
