package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.wear.WatchDebts
import org.dr460nf1r3.dragoneye.testing.fakes.contract.WatchDebtsContract

class FakeWatchDebtsTest : WatchDebtsContract() {
    override val debts: WatchDebts = FakeWatchDebts()
}
