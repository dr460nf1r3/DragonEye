package org.dr460nf1r3.dragoneye.lock

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.ConfirmationGuard
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.device.unlock.PromptedUnlock
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

private val DRAFT =
    SilenceDraft(
        matchers = listOf(LabelMatcher(name = "job", value = "node")),
        end = Instant.EPOCH,
        creator = "Dragon",
        comment = "Work",
    )

/** The confirmation of a large silence with the prompt of the app. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class UnlockPromptHostTest {
    @get:Rule
    val compose = createComposeRule()

    private val silences = FakeSilenceControl()
    private val unlock = PromptedUnlock()
    private val control =
        RemoteControl(
            source =
                FakeAlertSource().apply {
                    alerts += List(SAMPLE_PROFILE.silenceRules.confirmationLimit + 1, ::alert)
                },
            silences = silences,
            guard = ConfirmationGuard(FakeAppLockSettings(isEnabled = true), unlock),
        )
    private var isOnScreen by mutableStateOf(true)
    private var prompts = 0
    private var answer: (UnlockResult) -> Unit = {}

    @Before
    fun showHost() {
        compose.setContent {
            if (isOnScreen) {
                UnlockPromptHost(unlock) { onResult ->
                    answer = onResult
                    UnlockPrompt { prompts++ }
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `a large silence is saved after the unlock`() =
        runTest {
            val submission = async { submit() }
            runCurrent()
            assertEquals(1, prompts)
            assertEquals("nobody unlocked yet", emptyList<SilenceDraft>(), silences.saved)

            answer(UnlockResult.Unlocked)
            submission.await()

            assertEquals(listOf(DRAFT), silences.saved)
        }

    @Test
    fun `without the host on the screen a large silence is refused`() =
        runTest {
            val submission = async { submit() }
            runCurrent()

            compose.runOnIdle { isOnScreen = false }
            compose.waitForIdle()
            submission.await()
            submit()

            assertEquals(1, prompts)
            assertEquals(emptyList<SilenceDraft>(), silences.saved)
        }

    private suspend fun submit() = control.submit(SAMPLE_PROFILE, DRAFT, isConfirmed = true)

    private fun alert(number: Int) =
        Alert(
            fingerprint = Fingerprint("$number"),
            labels = mapOf("job" to "node"),
            annotations = emptyMap(),
            state = AlertState.ACTIVE,
            receivers = emptyList(),
            startedAt = Instant.EPOCH,
            silencedBy = emptyList(),
            generatorUrl = null,
        )
}
