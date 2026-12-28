package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.testing.fakes.contract.LogPagingContract

class FakeLogPagingTest : LogPagingContract() {
    override val server = FakeLogServer()
}
