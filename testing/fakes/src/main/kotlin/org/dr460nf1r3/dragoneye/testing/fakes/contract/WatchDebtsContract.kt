package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.wear.Debts
import org.dr460nf1r3.dragoneye.core.wear.WatchDebts
import org.junit.Assert.assertEquals
import org.junit.Test

abstract class WatchDebtsContract {
    protected abstract val debts: WatchDebts

    @Test
    fun `keeps each debt until the change removes it`() =
        runTest {
            assertEquals(Debts(), debts.read())

            val all = Debts(mapOf(HOME to null, WORK to ReadProblem.SIGNED_OUT), updates = setOf(HOME))
            debts.update { it.copy(removals = all.removals) }
            debts.update { it.copy(updates = all.updates) }
            assertEquals(all, debts.read())

            debts.update { it.copy(removals = it.removals - HOME) }
            assertEquals(all.copy(removals = mapOf(WORK to ReadProblem.SIGNED_OUT)), debts.read())
        }

    private companion object {
        val HOME = ProfileId("home")
        val WORK = ProfileId("work")
    }
}
