package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.contract.OfflineStoreContract

class FakeOfflineStoreTest : OfflineStoreContract() {
    override val store = FakeOfflineStore(profiles)

    override fun setFull(isFull: Boolean) {
        store.error = StackError.StorageFailed.takeIf { isFull }
    }
}
