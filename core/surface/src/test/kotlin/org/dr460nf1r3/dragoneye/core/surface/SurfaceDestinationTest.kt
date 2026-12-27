package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SurfaceDestinationTest {
    private val profiles = FakeProfileStore(HOME, OFFICE)

    @Test
    fun `makes the profile of the dashboard active`() =
        runTest {
            assertTrue(profiles.enter(SurfaceDestination.Dashboard(OFFICE.id, "mail")))

            assertEquals(OFFICE, profiles.active.first())
        }

    @Test
    fun `a deleted profile opens no screen and changes nothing`() =
        runTest {
            assertFalse(profiles.enter(SurfaceDestination.Alerts(ProfileId("gone"))))

            assertEquals(HOME, profiles.active.first())
        }

    @Test
    fun `a new silence needs a profile`() =
        runTest {
            assertTrue(profiles.enter(SurfaceDestination.NewSilence))
            assertFalse(FakeProfileStore().enter(SurfaceDestination.NewSilence))
        }
}
