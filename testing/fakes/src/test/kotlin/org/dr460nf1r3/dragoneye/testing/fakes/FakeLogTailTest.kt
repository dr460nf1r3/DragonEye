package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.testing.fakes.contract.LogTailContract

class FakeLogTailTest : LogTailContract() {
    override val server = FakeLogServer()
}
