package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.notify.PushDistributor
import org.dr460nf1r3.dragoneye.core.notify.PushDistributors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What the fake and the library of UnifiedPush must have in common. */
abstract class PushDistributorsContract {
    protected abstract val distributors: PushDistributors

    /** The apps on the phone, which is empty at first. */
    protected abstract val phone: MutableList<PushDistributor>

    @Test
    fun `without a distributor the user must install one`() =
        runTest {
            assertEquals(emptyList<PushDistributor>(), distributors.installed())
            assertNull(distributors.current())
        }

    @Test
    fun `the only distributor stays in use after the user installs a second one`() =
        runTest {
            phone += NTFY
            assertEquals(NTFY, distributors.current())

            phone += SUNUP

            assertEquals(NTFY, distributors.current())
        }

    @Test
    fun `with two distributors the user chooses`() =
        runTest {
            phone += listOf(NTFY, SUNUP)
            assertEquals(listOf(NTFY, SUNUP), distributors.installed())
            assertNull(distributors.current())

            distributors.choose(SUNUP)

            assertEquals(SUNUP, distributors.current())
        }

    @Test
    fun `the other distributor takes the place of one that the user removed`() =
        runTest {
            phone += listOf(NTFY, SUNUP)
            distributors.choose(SUNUP)

            phone -= SUNUP

            assertEquals(NTFY, distributors.current())
        }

    private companion object {
        val NTFY = PushDistributor(packageName = "io.heckel.ntfy", name = "ntfy")
        val SUNUP = PushDistributor(packageName = "org.unifiedpush.distributor.sunup", name = "Sunup")
    }
}
