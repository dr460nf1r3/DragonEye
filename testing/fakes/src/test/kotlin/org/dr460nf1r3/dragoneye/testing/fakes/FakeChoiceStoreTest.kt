package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.testing.fakes.contract.ChoiceStoreContract

class FakeChoiceStoreTest : ChoiceStoreContract() {
    override val store = FakeChoiceStore(FakeProfileOwners(sessionsOf(home, work)))
}
