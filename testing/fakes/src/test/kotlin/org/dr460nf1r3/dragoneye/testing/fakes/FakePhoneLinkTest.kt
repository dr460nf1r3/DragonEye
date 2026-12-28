package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.PhoneReply
import org.dr460nf1r3.dragoneye.core.wear.WatchAlerts
import org.dr460nf1r3.dragoneye.core.wear.WatchAnswer
import org.dr460nf1r3.dragoneye.testing.fakes.contract.PhoneLinkContract

class FakePhoneLinkTest : PhoneLinkContract() {
    override val link = FakePhoneLink()
    override val received get() = link.requests
    override val opened get() = link.opened

    override fun setConnected(isConnected: Boolean) {
        link.isPhoneConnected = isConnected
    }

    override fun writeOnPhone(alerts: WatchAlerts) {
        link.data.value = PhoneData.Alerts(listOf(alerts))
    }

    override fun answerOnPhone(answer: WatchAnswer) {
        link.answerTo(request = 0).complete(PhoneReply.Answered(answer))
    }
}
