package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

class ObservedAlertSourceTest {
    private val server = FakeAlertSource()
    private val seen = mutableListOf<Outcome<List<Alert>>>()
    private val source = ObservedAlertSource(server, setOf(AlertObserver { _, answer -> seen += answer }))
    private val disk = alert("alertname" to "Disk")
    private val node = alert("alertname" to "Node")

    @Test
    fun `an alert with two receivers counts one time`() =
        runTest {
            server.groups += AlertGroup(labels = emptyMap(), receiver = "phone", alerts = listOf(disk, node))
            server.groups += AlertGroup(labels = emptyMap(), receiver = "mail", alerts = listOf(disk))

            source.groups(SAMPLE_PROFILE)

            assertEquals(listOf(Outcome.Success(listOf(disk, node))), seen)
        }

    @Test
    fun `the observer also gets a failure`() =
        runTest {
            server.alerts += disk
            source.alerts(SAMPLE_PROFILE)
            server.error = StackError.Unreachable
            source.alerts(SAMPLE_PROFILE)
            source.groups(SAMPLE_PROFILE)

            val failure = Outcome.Failure(StackError.Unreachable)
            assertEquals(listOf(Outcome.Success(listOf(disk)), failure, failure), seen)
        }
}
