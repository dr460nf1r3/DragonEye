package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.RelayAccount
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistration
import org.dr460nf1r3.dragoneye.testing.stack.NtfyPhone
import org.dr460nf1r3.dragoneye.testing.stack.StackAlert
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.dr460nf1r3.dragoneye.testing.stack.eventually
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.util.UUID

/** A user of the group `db`, which only permits `team="db"`. A phone of the shared token gets each alert. */
class UserStackTest {
    private val name = "test-${UUID.randomUUID()}"
    private val member = RelayClient(relayUser(listOf("add", name, "--group", "db")))
    private val everybody = RelayClient(TestStack.relayToken)
    private val witness = NtfyPhone()
    private val witnessId = DeviceId.random()
    private val phone = NtfyPhone()
    private val database = StackAlert(mapOf("team" to "db"))
    private val web = StackAlert(mapOf("team" to "web"))

    @Before
    fun register() {
        assertEquals(204, everybody.register(witnessId, DeviceRegistration(witness.endpoint)))
        assertEquals(204, member.register(DeviceId.random(), DeviceRegistration(phone.endpoint)))
    }

    @After
    fun leave() {
        listOf(database, web).forEach(StackAlert::resolve)
        everybody.remove(witnessId)
        if (name in relayUser(listOf("list"))) relayUser(listOf("remove", name))
    }

    @Test
    fun `a member of a group gets only the alerts of the group`() =
        runTest {
            val curious = NtfyPhone()
            val matchers = listOf(LabelMatcher(name = "team", value = "web"))
            assertEquals(204, member.register(DeviceId.random(), DeviceRegistration(curious.endpoint, matchers)))

            val webPrint = fireAndWait(web)
            val databasePrint = fireAndWait(database)

            assertNotNull(eventually(read = { phone.firing(databasePrint) }) { true })
            assertNull(phone.firing(webPrint))
            listOf(webPrint, databasePrint).forEach { assertNull(curious.firing(it)) }
            assertEquals(listOf(database.name), historyOf(member))
            assertEquals(setOf(database.name, web.name), historyOf(everybody).toSet())
        }

    @Test
    fun `a removed user gets no push and no answer`() =
        runTest {
            val account = Json.decodeFromString<RelayAccount>(member.get(RelayAccount.PATH).second)
            assertEquals(name to 1, account.name to account.devices)

            relayUser(listOf("remove", name))
            val print = fireAndWait(database)

            assertNull(phone.firing(print))
            assertEquals(401, member.get(RelayAccount.PATH).first)
        }

    // The relay sends to all phones at the same time, so an alert of another phone is there soon after this one.
    private suspend fun fireAndWait(alert: StackAlert): Fingerprint {
        alert.fire()
        val print = eventually(read = { alert.fingerprint()?.let(::Fingerprint) }) { true }
        eventually(read = { witness.firing(print) }) { true }
        return print
    }

    private fun NtfyPhone.firing(alert: Fingerprint) = messageAbout(alert) { it.firing }

    private fun historyOf(client: RelayClient): List<String?> {
        val now = Clock.systemUTC().instant()
        val names =
            LabelMatcher(
                name = "alertname",
                value = "${database.name}|${web.name}",
                operation = LabelMatcher.Operation.MATCHES,
            )
        val range = TimeRange(start = now - Duration.ofHours(1), end = now + Duration.ofMinutes(1))
        val (status, body) =
            client
                .post(path = HistoryQuery.PATH, body = Json.encodeToString(HistoryQuery(range, listOf(names))))
        assertEquals(200, status)
        return Json.decodeFromString<HistoryPage>(body).occurrences.map { it.labels["alertname"] }
    }
}
