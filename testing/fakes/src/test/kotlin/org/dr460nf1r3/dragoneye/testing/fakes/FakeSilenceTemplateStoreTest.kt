package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.contract.SilenceTemplateStoreContract

class FakeSilenceTemplateStoreTest : SilenceTemplateStoreContract() {
    override val store = FakeSilenceTemplateStore()

    override fun breakWrites() {
        store.error = StackError.StorageFailed
    }

    override fun repairWrites() {
        store.error = null
    }
}
