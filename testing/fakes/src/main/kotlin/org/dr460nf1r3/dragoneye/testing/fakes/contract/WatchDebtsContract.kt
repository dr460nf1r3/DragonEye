package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.wear.WatchDebts
import org.junit.Assert.assertEquals
import org.junit.Test

abstract class WatchDebtsContract {
    protected abstract val debts: WatchDebts

    @Test
    fun `keeps each profile with its problem until the change removes it`() =
        runTest {
            assertEquals(emptyMap<ProfileId, ReadProblem?>(), debts.read())

            debts.update { it + (HOME to null) }
            debts.update { it + (WORK to ReadProblem.SIGNED_OUT) }
            assertEquals(mapOf(HOME to null, WORK to ReadProblem.SIGNED_OUT), debts.read())

            debts.update { it - HOME }
            assertEquals(mapOf(WORK to ReadProblem.SIGNED_OUT), debts.read())
        }

    private companion object {
        val HOME = ProfileId("home")
        val WORK = ProfileId("work")
    }
}
