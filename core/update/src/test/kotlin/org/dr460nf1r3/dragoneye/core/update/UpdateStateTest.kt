package org.dr460nf1r3.dragoneye.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class UpdateStateTest {
    private val installed = versionOf("1.2.3")
    private val newer = Release(versionOf("1.3.0"), changes = "- A")
    private val on = UpdateState(choice = UpdateChoice.ON)

    @Test
    fun `a notice exists only for a higher version and while the check is on`() {
        assertEquals(newer, on.copy(latest = newer).noticeFor(installed))

        assertNull("the same version", on.copy(latest = newer).noticeFor(newer.version))
        assertNull("a lower version", on.copy(latest = newer).noticeFor(versionOf("2.0.0")))
        assertNull("no result", on.noticeFor(installed))
        assertNull("the check is off", UpdateState(latest = newer).noticeFor(installed))
    }

    @Test
    fun `turning the check off forgets each result, but not the version that the user knows`() {
        val state =
            on.copy(latest = newer, checkedAt = Instant.EPOCH, announced = newer.version, known = installed)

        assertEquals(UpdateState(choice = UpdateChoice.OFF, known = installed), state.choose(isOn = false))
        assertEquals(on, UpdateState().choose(isOn = true))
    }

    @Test
    fun `an update shows its card until the user has seen it`() {
        val first = UpdateState().startWith(installed)
        assertNull("a new installation", first.cardFor(installed, hasProfile = false))

        val updated = first.copy(choice = UpdateChoice.OFF).startWith(newer.version)

        assertEquals(StartCard.UPDATED, updated.cardFor(newer.version, hasProfile = true))
        assertEquals("a second start", updated, updated.startWith(newer.version))
        assertNull(updated.seen(newer.version).cardFor(newer.version, hasProfile = true))
    }

    @Test
    fun `an older version after a reset of the app shows no card`() {
        val state = UpdateState(choice = UpdateChoice.OFF, known = newer.version)

        assertNull(state.cardFor(installed, hasProfile = true))
    }

    @Test
    fun `asks only a user who has a profile and gave no answer`() {
        val state = UpdateState(known = installed)

        assertEquals(StartCard.QUESTION, state.cardFor(installed, hasProfile = true))
        assertNull("the onboarding asks", state.cardFor(installed, hasProfile = false))
        listOf(true, false).forEach { answer ->
            assertNull(state.choose(answer).cardFor(installed, hasProfile = true))
        }
    }

    @Test
    fun `the news of an update come before the question`() {
        val state = UpdateState(known = installed)

        assertEquals(StartCard.UPDATED, state.cardFor(newer.version, hasProfile = true))
        assertEquals(StartCard.QUESTION, state.seen(newer.version).cardFor(newer.version, hasProfile = true))
    }
}
