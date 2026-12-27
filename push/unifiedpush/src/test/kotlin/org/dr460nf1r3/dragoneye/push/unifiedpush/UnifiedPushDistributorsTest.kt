package org.dr460nf1r3.dragoneye.push.unifiedpush

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UnifiedPushDistributorsTest {
    @Test
    fun `without a distributor the user must install one`() =
        runTest {
            val distributors = UnifiedPushDistributors(FakeConnector())

            assertEquals(emptyList<Any>(), distributors.installed())
            assertNull(distributors.current())
        }

    @Test
    fun `the only distributor stays in use after the user installs a second one`() =
        runTest {
            val connector = FakeConnector(NTFY)
            val distributors = UnifiedPushDistributors(connector)

            assertEquals(NTFY, distributors.current())
            connector.installed += SUNUP

            assertEquals(NTFY, distributors.current())
        }

    @Test
    fun `with two distributors the user chooses`() =
        runTest {
            val distributors = UnifiedPushDistributors(FakeConnector(NTFY, SUNUP))

            assertEquals(listOf(NTFY, SUNUP), distributors.installed())
            assertNull(distributors.current())
            distributors.choose(SUNUP)

            assertEquals(SUNUP, distributors.current())
        }

    @Test
    fun `the other distributor takes the place of one that the user removed`() =
        runTest {
            val connector = FakeConnector(NTFY, SUNUP)
            val distributors = UnifiedPushDistributors(connector)
            distributors.choose(SUNUP)

            connector.installed -= SUNUP

            assertEquals(NTFY, distributors.current())
        }
}
