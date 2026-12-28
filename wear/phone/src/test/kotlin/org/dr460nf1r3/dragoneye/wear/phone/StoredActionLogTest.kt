package org.dr460nf1r3.dragoneye.wear.phone

import org.dr460nf1r3.dragoneye.core.wear.ActionLog
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceStore
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ActionLogContract

class StoredActionLogTest : ActionLogContract() {
    override val log: ActionLog = StoredActionLog(FakeSurfaceStore())
}
