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
    fun `each app can say that it is a distributor, so also the only one waits for the user`() =
        runTest {
            phone += NTFY

            assertEquals(listOf(NTFY), distributors.installed())
            assertNull(distributors.current())
        }

    @Test
    fun `the choice of the user stays after the installation of another one`() =
        runTest {
            phone += NTFY
            distributors.choose(NTFY)

            phone += SUNUP

            assertEquals(NTFY, distributors.current())
        }

    @Test
    fun `another distributor does not take the place of one that the user removed`() =
        runTest {
            phone += listOf(NTFY, SUNUP)
            distributors.choose(SUNUP)
            assertEquals(SUNUP, distributors.current())

            phone -= SUNUP

            assertNull(distributors.current())
        }

    private companion object {
        val NTFY = PushDistributor(packageName = "io.heckel.ntfy", name = "ntfy")
        val SUNUP = PushDistributor(packageName = "org.unifiedpush.distributor.sunup", name = "Sunup")
    }
}
