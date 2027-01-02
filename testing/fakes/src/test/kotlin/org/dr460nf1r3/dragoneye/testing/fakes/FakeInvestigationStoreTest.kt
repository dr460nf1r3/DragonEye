package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.contract.InvestigationStoreContract

class FakeInvestigationStoreTest : InvestigationStoreContract() {
    override val store = FakeInvestigationStore()

    override fun breakWrites() {
        store.error = StackError.StorageFailed
    }

    override fun repairWrites() {
        store.error = null
    }
}
