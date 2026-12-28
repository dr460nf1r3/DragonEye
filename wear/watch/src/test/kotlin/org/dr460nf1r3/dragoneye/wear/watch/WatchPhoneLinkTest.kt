package org.dr460nf1r3.dragoneye.wear.watch

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.wear.PhoneLink
import org.dr460nf1r3.dragoneye.core.wear.PhoneReply
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.core.wear.WatchAlerts
import org.dr460nf1r3.dragoneye.core.wear.WatchAnswer
import org.dr460nf1r3.dragoneye.core.wear.WatchPaths
import org.dr460nf1r3.dragoneye.core.wear.WatchRequest
import org.dr460nf1r3.dragoneye.testing.fakes.contract.PhoneLinkContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

private val REFRESH = WatchRequest.Refresh(ProfileId("home"))

@OptIn(ExperimentalCoroutinesApi::class)
class WatchPhoneLinkTest : PhoneLinkContract() {
    private val dataLayer = FakeWatchDataLayer()
    override val link: PhoneLink = WatchPhoneLink(dataLayer)
    override val received get() = dataLayer.requests.map(::requestIn)
    override val opened get() = dataLayer.opened.map { PhoneTarget.parse(it)!! }

    override fun setConnected(isConnected: Boolean) {
        dataLayer.isConnected = isConnected
    }

    override fun writeOnPhone(alerts: WatchAlerts) {
        dataLayer.stored.value =
            mapOf(WatchPaths.itemOf(alerts.profile) to alerts.toBytes(), "/other" to alerts.copy(name = "x").toBytes())
    }

    override fun answerOnPhone(answer: WatchAnswer) {
        val content = Json.encodeToString(WatchAnswer.serializer(), answer)
        dataLayer.answer.complete("""{"version":1,"content":$content}""".encodeToByteArray())
    }

    @Test
    fun `an action that lost its connection can still run on the phone`() =
        runTest {
            dataLayer.answer.complete(null)

            assertEquals(PhoneReply.NoAnswer, link.send(REFRESH))
        }

    @Test
    fun `an answer without content can hide an action that the phone did`() =
        runTest {
            dataLayer.answer.complete(byteArrayOf())

            assertEquals(PhoneReply.NoAnswer, link.send(REFRESH))
        }

    @Test
    fun `a phone that does not answer leaves the user waiting for 20 seconds`() =
        runTest {
            assertEquals(PhoneReply.NoAnswer, link.send(REFRESH))
            assertEquals(20_000L, currentTime)
        }

    @Test
    fun `says that the phone opened nothing`() =
        runTest {
            dataLayer.isOpening = false

            assertFalse(link.open(PhoneTarget(ProfileId("home"), alert = null)))
        }

    private fun requestIn(content: ByteArray): WatchRequest {
        val message = Json.parseToJsonElement(content.decodeToString()).jsonObject
        return Json.decodeFromJsonElement(WatchRequest.serializer(), message.getValue("content"))
    }
}
