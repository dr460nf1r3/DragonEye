package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ProfileStoreContract

class FakeProfileStoreTest : ProfileStoreContract() {
    override val store = FakeProfileStore()

    override fun breakWrites() {
        store.error = StackError.StorageFailed
    }
}
