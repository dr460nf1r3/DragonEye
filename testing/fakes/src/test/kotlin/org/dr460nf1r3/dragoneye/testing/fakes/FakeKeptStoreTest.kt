package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.testing.fakes.contract.KeptStoreContract

class FakeKeptStoreTest : KeptStoreContract() {
    private val store = FakeKeptStore { profile -> user?.takeIf { profile.grafanaUrl == grafanaUrl } }

    override fun store() = store
}
