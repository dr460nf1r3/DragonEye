package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.testing.fakes.contract.RecentDashboardStoreContract

class FakeRecentDashboardStoreTest : RecentDashboardStoreContract() {
    override val store = FakeRecentDashboardStore(owners)
}
