package org.dr460nf1r3.dragoneye.feature.assistant.entry

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.feature.assistant.CLOUD
import org.dr460nf1r3.dragoneye.feature.assistant.FakeAssistantSettings
import org.dr460nf1r3.dragoneye.feature.assistant.name
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.own
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class AssistantEntryViewModelTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    private val settings = FakeAssistantSettings(CLOUD)

    @Test
    fun `the entry has the model of the profile`() =
        runTest {
            val viewModel = AssistantEntryViewModel(FakeProfileStore(SAMPLE_PROFILE).own(), settings)
            assertEquals(AssistantEntry("Home", model = null), viewModel.state.first { it != null })

            settings.choose(SAMPLE_PROFILE.id, AssistantChoice(CLOUD.id))

            assertEquals(AssistantEntry("Home", CLOUD.name()), viewModel.state.first { it?.model != null })
        }

    @Test
    fun `a phone without a profile has no entry`() =
        runTest {
            val viewModel = AssistantEntryViewModel(FakeProfileStore().own(), settings)

            assertNull(viewModel.state.value)
        }
}
