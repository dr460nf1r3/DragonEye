package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.Deferred
import org.dr460nf1r3.dragoneye.core.model.DeviceUnlock
import org.dr460nf1r3.dragoneye.core.model.UnlockResult

class FakeDeviceUnlock(
    var result: UnlockResult = UnlockResult.Unlocked,
) : DeviceUnlock {
    /** The person answers with it later, in place of the [result]. */
    var wait: Deferred<UnlockResult>? = null
    var requests = 0
        private set

    override suspend fun request(): UnlockResult {
        requests++
        return wait?.await() ?: result
    }
}
