package org.dr460nf1r3.dragoneye.wear.phone

import org.dr460nf1r3.dragoneye.core.wear.WatchDebts
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceStore
import org.dr460nf1r3.dragoneye.testing.fakes.contract.WatchDebtsContract

class StoredWatchDebtsTest : WatchDebtsContract() {
    private val surfaces = FakeSurfaceStore()
    override val debts: WatchDebts = StoredWatchDebts { surfaces }
}
