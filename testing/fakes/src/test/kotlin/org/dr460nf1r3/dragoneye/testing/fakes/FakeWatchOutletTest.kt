package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.contract.WatchOutletContract

class FakeWatchOutletTest : WatchOutletContract() {
    override val outlet = FakeWatchOutlet()

    override fun setPaired(isPaired: Boolean) {
        outlet.isPaired = isPaired
    }

    override fun setBroken(isBroken: Boolean) {
        outlet.isBroken = isBroken
    }

    override fun putForeign(
        profile: ProfileId,
        bytes: ByteArray,
    ) {
        outlet.put(profile, bytes)
    }
}
