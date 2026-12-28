package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.contract.UpdateSettingsContract

class FakeUpdateSettingsTest : UpdateSettingsContract() {
    override val settings = FakeUpdateSettings()

    override fun setFull(isFull: Boolean) {
        settings.error = StackError.StorageFailed.takeIf { isFull }
    }
}
