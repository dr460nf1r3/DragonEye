package org.dr460nf1r3.dragoneye.data.alertmanager

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceObserver
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

/** Without it, a phone with a relay does not learn of a silence that its user created in the app. */
class AnnouncedSilenceControlTest {
    private val server = FakeSilenceControl()
    private val changed = mutableListOf<ProfileId>()
    private val seen = mutableListOf<Outcome<List<Silence>>>()
    private val control =
        AnnouncedSilenceControl(server, { changed += it }, setOf(SilenceObserver { _, all -> seen += all }))
    private val draft =
        SilenceDraft(
            matchers = listOf(LabelMatcher(name = "alertname", value = "Disk")),
            end = Instant.EPOCH,
            creator = "Dragon",
            comment = "New disks",
        )

    @Test
    fun `tells each change that the server accepted`() =
        runTest {
            val id = control.save(SAMPLE_PROFILE, draft).expectSuccess()
            assertEquals(listOf(SAMPLE_PROFILE.id), changed)

            control.expire(SAMPLE_PROFILE, id).expectSuccess()
            assertEquals(2, changed.size)
        }

    @Test
    fun `tells a change whose answer is lost, because the server can have it`() =
        runTest {
            server.areAnswersLost = true

            control.save(SAMPLE_PROFILE, draft)
            control.expire(SAMPLE_PROFILE, server.silences.single().id)

            assertEquals(2, changed.size)
        }

    @Test
    fun `the observers get each answer`() =
        runTest {
            control.save(SAMPLE_PROFILE, draft)
            val answer = control.silences(SAMPLE_PROFILE)
            server.error = StackError.Unreachable
            val failure = control.silences(SAMPLE_PROFILE)

            assertEquals(listOf(answer, failure), seen)
        }

    @Test
    fun `a read and a refused write are no change`() =
        runTest {
            control.silences(SAMPLE_PROFILE)
            server.error = StackError.Forbidden("Viewer")
            control.save(SAMPLE_PROFILE, draft)

            assertEquals(emptyList<ProfileId>(), changed)
        }
}
