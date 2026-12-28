package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.testing.fakes.contract.LogSourceContract

class FakeLogSourceTest : LogSourceContract() {
    override val server = FakeLogServer()
}
