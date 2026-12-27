package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.contract.QueryLogStoreContract

class FakeQueryLogStoreTest : QueryLogStoreContract() {
    override val store = FakeQueryLogStore()

    override fun breakWrites() {
        store.error = StackError.StorageFailed
    }

    override fun repairWrites() {
        store.error = null
    }
}
