package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.testing.fakes.contract.PushDistributorsContract

class FakePushDistributorsTest : PushDistributorsContract() {
    override val distributors = FakePushDistributors()
    override val phone get() = distributors.installed
}
