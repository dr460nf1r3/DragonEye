package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.DeviceUnlock
import org.dr460nf1r3.dragoneye.core.model.UnlockResult

class FakeDeviceUnlock(
    var result: UnlockResult = UnlockResult.Unlocked,
) : DeviceUnlock {
    var requests = 0
        private set

    override suspend fun request(): UnlockResult {
        requests++
        return result
    }
}
