package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import org.dr460nf1r3.dragoneye.core.wear.PhoneAnswer
import org.dr460nf1r3.dragoneye.core.wear.PhoneLink
import org.dr460nf1r3.dragoneye.core.wear.SyncProof

class FakePhoneLink : PhoneLink {
    override val proof = MutableStateFlow<SyncProof?>(null)

    /** The phone needs time until a test completes it. */
    val answer = CompletableDeferred<PhoneAnswer>()
    var requests = 0
        private set

    override suspend fun ask(): PhoneAnswer {
        requests++
        return answer.await()
    }
}
