package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.contract.AssistantSettingsContract

class FakeAssistantSettingsTest : AssistantSettingsContract() {
    override val store = FakeAssistantSettings(profiles = profiles)

    override fun setFull(isFull: Boolean) {
        store.error = StackError.StorageFailed.takeIf { isFull }
    }
}
