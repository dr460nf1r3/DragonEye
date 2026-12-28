package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.wear.ActionLog
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ActionLogContract

class FakeActionLogTest : ActionLogContract() {
    override val log: ActionLog = FakeActionLog()
}
