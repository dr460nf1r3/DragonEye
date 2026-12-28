package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val ITEM =
    """{"version":1,"content":{"profile":"home","name":"Home","isActive":true,"reading":{"last":{"value":""" +
        """{"counts":{"CRITICAL":1},"details":{"alerts":[{"fingerprint":"00000000000000a1","name":"DiskFull",""" +
        """"severity":"CRITICAL","summary":"The disk of db-1 is full","startedAt":"2026-12-27T12:00:00Z",""" +
        """"isSilenced":false,"labels":{"instance":"db-1"}}],"total":1}},"readAt":"2026-12-27T14:00:00Z"}},"isAppLocked":false}}"""

/** The two apps have an update of their own, so each of them meets the bytes of another version. */
class WatchFormatTest {
    @Test
    fun `the format of an item does not change without a new version`() {
        assertEquals(ITEM, SAMPLE_WATCH_ALERTS.toBytes().decodeToString())
        assertEquals(SAMPLE_WATCH_ALERTS, WatchAlerts.decode(ITEM.encodeToByteArray()))
    }

    @Test
    fun `the format of the requests does not change without a new version`() {
        val home = ProfileId("home")
        val requests =
            mapOf(
                WatchRequest.Refresh(home) to """{"type":"refresh","profile":"home"}""",
                WatchRequest.Refresh() to """{"type":"refresh"}""",
                WatchRequest.Undo("1", WatchLock.UNLOCKED) to """{"type":"undo","id":"1","lock":"UNLOCKED"}""",
                WatchRequest.Act(
                    id = "1",
                    profile = home,
                    alert = DISK,
                    action = NotificationAction.SILENCE_ONE_HOUR,
                    lock = WatchLock.NOT_SET_UP,
                    sentAt = NOW,
                ) to
                    """{"type":"act","id":"1","profile":"home","alert":"00000000000000a1",""" +
                    """"action":"SILENCE_ONE_HOUR","lock":"NOT_SET_UP","sentAt":"2026-12-27T14:00:00Z"}""",
            )

        requests.forEach { (request, text) ->
            assertEquals("""{"version":1,"content":$text}""", request.toBytes().decodeToString())
        }
    }

    @Test
    fun `the format of the answers does not change without a new version`() {
        val answers =
            mapOf(
                """{"type":"refreshed"}""" to WatchAnswer.Refreshed,
                """{"type":"silenced"}""" to WatchAnswer.Silenced,
                """{"type":"taken-back"}""" to WatchAnswer.TakenBack,
                """{"type":"too-late"}""" to WatchAnswer.TooLate,
                """{"type":"nothing-to-do"}""" to WatchAnswer.NothingToDo,
                """{"type":"confirm-on-phone"}""" to WatchAnswer.ConfirmOnPhone,
                """{"type":"unknown"}""" to WatchAnswer.Unknown,
                """{"type":"not-written"}""" to WatchAnswer.NotWritten,
                """{"type":"refused","refusal":"APP_LOCKED"}""" to WatchAnswer.Refused(Refusal.APP_LOCKED),
                """{"type":"failed","problem":"SIGNED_OUT"}""" to WatchAnswer.Failed(ReadProblem.SIGNED_OUT),
            )

        answers.forEach { (text, answer) -> assertEquals(PhoneReply.Answered(answer), replyOf(version = 1, text)) }
    }

    @Test
    fun `an answer of another version says which app needs the update`() {
        assertEquals(PhoneReply.UpdateWatch, replyOf(version = 2, """{"type":"later"}"""))
        assertEquals(PhoneReply.UpdatePhone, replyOf(version = 0, """{"type":"before"}"""))
        assertEquals(PhoneReply.NoAnswer, replyOf(version = 1, """{"type":"later"}"""))
        assertEquals(PhoneReply.NoAnswer, PhoneReply.from(ByteArray(0)))
    }

    @Test
    fun `an item of another version tells the watch what to update`() {
        assertEquals(PhoneData.Missing, PhoneData.from(emptyList()))
        assertEquals(PhoneData.UpdateWatch, dataOf(ITEM, """{"version":2,"content":3}"""))
        assertEquals(PhoneData.UpdatePhone, dataOf("""{"version":0}"""))
        assertEquals(
            PhoneData.Alerts(listOf(SAMPLE_WATCH_ALERTS), isComplete = false),
            dataOf("""{"version":0}""", ITEM),
        )
    }

    /** The user updates the two apps one after the other. */
    @Test
    fun `an item of a phone that does not know the reason for hidden names is not broken`() {
        val item = ITEM.replace(oldValue = ""","isAppLocked":false""", newValue = "")

        assertEquals(SAMPLE_WATCH_ALERTS.copy(isAppLocked = null), WatchAlerts.decode(item.encodeToByteArray()))
    }

    @Test
    fun `a new field does not break the older app`() {
        val objects = listOf(""""content":{""", """"reading":{""", """"last":{""", """"details":{""", """[{""")
        val item =
            objects.fold("""{"new":1,""" + ITEM.drop(1)) { text, start ->
                text.replace(oldValue = start, newValue = """$start"new":[1],""")
            }

        assertEquals(objects.size, item.split(""""new":[1]""").size - 1)
        assertEquals(SAMPLE_WATCH_ALERTS, WatchAlerts.decode(item.encodeToByteArray()))
    }

    @Test
    fun `broken bytes are no content and no exception`() {
        val time = ITEM.replace(oldValue = "2026-12-27T12:00:00Z", newValue = "noon")
        listOf("", "3", "{}", "\u0000", """{"version":1}""", time).forEach { text ->
            assertNull(text, WatchAlerts.decode(text.encodeToByteArray()))
            assertEquals(text, PhoneData.Alerts(emptyList(), isComplete = false), dataOf(text))
        }
    }

    /** The Data Layer does not tell the watch about an item with equal bytes. */
    @Test
    fun `the same content has the same bytes`() {
        assertArrayEquals(SAMPLE_WATCH_ALERTS.toBytes(), SAMPLE_WATCH_ALERTS.copy().toBytes())
    }

    private fun dataOf(vararg items: String) = PhoneData.from(items.map { it.encodeToByteArray() })

    private fun replyOf(
        version: Int,
        content: String,
    ) = PhoneReply.from("""{"version":$version,"content":$content}""".encodeToByteArray())
}
