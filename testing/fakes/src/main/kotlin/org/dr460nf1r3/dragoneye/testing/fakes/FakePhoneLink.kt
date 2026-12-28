package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.PhoneLink
import org.dr460nf1r3.dragoneye.core.wear.PhoneReply
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.core.wear.WatchRequest

class FakePhoneLink : PhoneLink {
    override val data = MutableStateFlow<PhoneData>(PhoneData.Missing)
    var isPhoneConnected = true
    val requests = mutableListOf<WatchRequest>()

    /** What the app of the phone opened. */
    val opened = mutableListOf<PhoneTarget>()

    // By the order of the requests. The phone needs time until a test completes one.
    private val answers = mutableListOf<CompletableDeferred<PhoneReply>>()

    fun answerTo(request: Int): CompletableDeferred<PhoneReply> {
        while (answers.size <= request) answers += CompletableDeferred<PhoneReply>()
        return answers[request]
    }

    override suspend fun send(request: WatchRequest): PhoneReply {
        if (!isPhoneConnected) return PhoneReply.NoPhone
        requests += request
        return answerTo(requests.lastIndex).await()
    }

    override suspend fun open(target: PhoneTarget): Boolean {
        if (isPhoneConnected) opened += target
        return isPhoneConnected
    }
}
