package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.kept.OfflineStore
import org.dr460nf1r3.dragoneye.core.kept.ProfileOffline
import org.dr460nf1r3.dragoneye.core.kept.RefreshInterval
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

abstract class OfflineStoreContract :
    ProfileStatesContract<ProfileOffline>(ProfileOffline(), ProfileOffline(RefreshInterval.DAY)) {
    abstract override val store: OfflineStore

    @Test
    fun `keeps data and refreshes nothing until the user decides`() =
        runTest {
            assertEquals(true, store.enabled.first())
            assertEquals(ProfileOffline(interval = null, isUnmeteredOnly = true, isChargingOnly = true), state())
        }

    @Test
    fun `each profile has its own state`() =
        runTest {
            store.updateState(HOME) { it.copy(interval = RefreshInterval.HOUR) }
            store.updateState(HOME) { it.copy(hasStars = true) }

            assertEquals(ProfileOffline(RefreshInterval.HOUR, hasStars = true), state())
            assertEquals(ProfileOffline(), store.state(ProfileId("work")).first())
        }

    @Test
    fun `a full phone changes nothing and says so`() =
        runTest {
            store.setEnabled(true)
            setFull(true)

            assertEquals(FAILED, store.setEnabled(false))
            assertEquals(FAILED, store.updateState(HOME) { it.copy(interval = RefreshInterval.DAY) })
            assertEquals(true to ProfileOffline(), store.enabled.first() to state())

            setFull(false)
            assertEquals(Outcome.Success(Unit), store.setEnabled(false))
            assertEquals(false, store.enabled.first())
        }

    private suspend fun state() = store.state(HOME).first()

    private companion object {
        val HOME = SAMPLE_PROFILE.id
    }
}
