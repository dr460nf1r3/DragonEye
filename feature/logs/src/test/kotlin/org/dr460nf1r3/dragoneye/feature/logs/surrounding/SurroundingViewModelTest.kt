package org.dr460nf1r3.dragoneye.feature.logs.surrounding

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.logs.LogQuery.Direction
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.logs.surrounding.SurroundingResult
import org.dr460nf1r3.dragoneye.core.logs.surrounding.SurroundingRuns
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.feature.logs.LOGS_NOW
import org.dr460nf1r3.dragoneye.feature.logs.LOGS_PROFILE
import org.dr460nf1r3.dragoneye.feature.logs.navigation.SurroundingKey
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogSettingsStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.own
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class SurroundingViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val source = FakeLogSource().apply { stored += NEWER_LINES + OLDER_LINES }
    private val profiles = FakeProfileStore(LOGS_PROFILE)
    private val settings = FakeLogSettingsStore()

    @Test
    fun `shows the lines as the settings of the logs say`() =
        runTest {
            settings.settings.value = LogSettings(isWrapped = false)
            val viewModel = viewModel()
            viewModel.state.launchIn(backgroundScope)
            runCurrent()

            val state = viewModel.state.value
            assertFalse(state.isWrapped)
            assertEquals(
                NEWER_LINES + OLDER_LINES,
                state.result.lines?.run { lines.map { it.line } },
            )
        }

    /** The UID of a data source means another one in another Grafana. */
    @Test
    fun `the lines go with their profile, and no request goes to another one`() =
        runTest {
            val viewModel = viewModel()
            viewModel.state.launchIn(backgroundScope)
            runCurrent()
            val asked = source.asked

            val work = LOGS_PROFILE.copy(id = ProfileId("work"), grafanaUrl = "https://grafana.example")
            profiles.save(work)
            profiles.activate(work.id)
            runCurrent()
            viewModel.retry()
            viewModel.load(Direction.BACKWARD)
            runCurrent()

            assertEquals(SurroundingResult(), viewModel.state.value.result)
            assertEquals(asked, source.asked)
        }

    private fun viewModel() =
        SurroundingViewModel(
            key = SurroundingKey(surroundingState().place),
            own = profiles.own(FakeSessions()),
            store = settings,
            clock = fixedClock(),
            runs = surroundingRuns(source),
        )
}

internal fun fixedClock(): Clock = Clock.fixed(LOGS_NOW, ZoneOffset.UTC)

internal fun surroundingRuns(source: FakeLogSource) = SurroundingRuns(source, fixedClock(), Dispatchers.Main)
