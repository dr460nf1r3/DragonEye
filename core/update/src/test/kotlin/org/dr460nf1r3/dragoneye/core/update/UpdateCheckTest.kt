package org.dr460nf1r3.dragoneye.core.update

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeReleaseSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeUpdateDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeUpdateSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class UpdateCheckTest {
    private val now = Instant.parse("2026-12-27T06:00:00Z")
    private val newer = Release(versionOf("1.3.0"), changes = "- A")
    private val source = FakeReleaseSource(newer)
    private val settings = FakeUpdateSettings(UpdateState(choice = UpdateChoice.ON))
    private val display = FakeUpdateDisplay()
    private val check =
        UpdateCheck(
            source = source,
            settings = settings,
            display = display,
            installed = versionOf("1.2.3"),
            clock = Clock.fixed(now, ZoneOffset.UTC),
        )

    @Test
    fun `keeps the result and announces a version one time`() =
        runTest {
            assertNull(check.run())
            check.run()

            val expected =
                UpdateState(choice = UpdateChoice.ON, latest = newer, checkedAt = now, announced = newer.version)
            assertEquals(expected, settings.state.value)
            assertEquals(listOf(newer.version), display.announced)
        }

    @Test
    fun `announces the next version again`() =
        runTest {
            check.run()
            source.answer = ReleaseAnswer.Found(newer.copy(version = versionOf("1.3.1")))

            check.run()

            assertEquals(listOf("1.3.0", "1.3.1").map(::versionOf), display.announced)
        }

    @Test
    fun `announces nothing for the installed version`() =
        runTest {
            source.answer = ReleaseAnswer.Found(newer.copy(version = versionOf("1.2.3")))

            check.run()

            assertEquals(now, settings.state.value.checkedAt)
            assertEquals(emptyList<ReleaseVersion>(), display.announced)
        }

    @Test
    fun `a failure keeps the last result`() =
        runTest {
            check.run()
            val before = settings.state.value
            source.answer = ReleaseAnswer.Failed(CheckFailure.LIMIT_REACHED)

            assertEquals(CheckFailure.LIMIT_REACHED, check.run())

            assertEquals(before, settings.state.value)
        }

    @Test
    fun `sends no request without the consent`() =
        runTest {
            listOf(UpdateChoice.UNANSWERED, UpdateChoice.OFF).forEach { choice ->
                settings.state.value = UpdateState(choice = choice)
                check.run()
            }

            assertEquals(0, source.requests)
        }

    @Test
    fun `an answer that comes after the user turned the check off is lost`() =
        runTest {
            source.beforeAnswer = { settings.update { it.choose(isOn = false) } }

            check.run()

            assertEquals(UpdateState(choice = UpdateChoice.OFF), settings.state.value)
            assertEquals(emptyList<ReleaseVersion>(), display.announced)
        }

    /** Otherwise each check of a phone without free storage would post the notification again. */
    @Test
    fun `announces nothing that it cannot remember`() =
        runTest {
            settings.error = StackError.StorageFailed

            check.run()

            assertEquals(emptyList<ReleaseVersion>(), display.announced)
        }
}
