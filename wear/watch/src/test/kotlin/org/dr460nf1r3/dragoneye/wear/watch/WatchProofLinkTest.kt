package org.dr460nf1r3.dragoneye.wear.watch

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.wear.PhoneAnswer
import org.dr460nf1r3.dragoneye.core.wear.SyncProof
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class WatchProofLinkTest {
    private val dataLayer = FakeWatchDataLayer()
    private val link = WatchProofLink(dataLayer)
    private val old = SyncProof(count = 9, Instant.parse("2026-12-27T12:30:05Z"))
    private val new = SyncProof(count = 1, Instant.parse("2026-12-27T12:31:05Z"))

    @Test
    fun `shows the newest item if two phones wrote one`() =
        runTest {
            assertNull("no phone wrote", link.proof.first())

            dataLayer.stored.value = mapOf(SyncProof.ITEM_PATH to listOf(new, old).map(SyncProof::toBytes))

            assertEquals(new, link.proof.first())
        }

    @Test
    fun `an item of another version is not shown`() =
        runTest {
            dataLayer.stored.value = mapOf(SyncProof.ITEM_PATH to listOf("later".encodeToByteArray(), old.toBytes()))

            assertEquals(old, link.proof.first())
        }

    @Test
    fun `gives the answer of the phone`() =
        runTest {
            dataLayer.replies[SyncProof.REQUEST_PATH] = Reply.Content(new.toBytes())

            assertEquals(PhoneAnswer.Written(new), link.ask())
        }

    @Test
    fun `says why there is no answer`() =
        runTest {
            dataLayer.replies[SyncProof.REQUEST_PATH] = Reply.Failed(code = 15)
            assertEquals(PhoneAnswer.Failed(code = 15), link.ask())

            dataLayer.replies[SyncProof.REQUEST_PATH] = Reply.Content(ByteArray(0))
            assertEquals("the phone could not write", PhoneAnswer.Failed(code = null), link.ask())

            dataLayer.phones = emptyMap()
            assertEquals(PhoneAnswer.NoPhone, link.ask())
        }
}
