package org.dr460nf1r3.dragoneye.push.unifiedpush

import org.dr460nf1r3.dragoneye.core.notify.PushDistributors
import org.dr460nf1r3.dragoneye.testing.fakes.contract.PushDistributorsContract

class UnifiedPushDistributorsTest : PushDistributorsContract() {
    private val connector = FakeConnector()
    override val distributors: PushDistributors = UnifiedPushDistributors(connector)
    override val phone get() = connector.installed
}
