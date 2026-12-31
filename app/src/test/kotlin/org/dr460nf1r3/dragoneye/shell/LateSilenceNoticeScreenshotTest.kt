package org.dr460nf1r3.dragoneye.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblem
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val NO_ANSWER =
    SilenceProblem(
        profile = SAMPLE_PROFILE,
        owner = "dragon",
        write = SilenceProblem.Write.SAVE,
        reason = SilenceProblem.Reason.Failed(StackError.AnswerLost),
    )

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LateSilenceNoticeScreenshotTest {
    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h500dp-night-xhdpi")
    fun `above a screen`() =
        picture("LateSilence") {
            LateSilenceNotice(problem = NO_ANSWER, active = SAMPLE_PROFILE.id, onClose = {}) { Content() }
        }

    @Test
    @Config(qualifiers = "w400dp-h700dp-notnight-xhdpi")
    fun `below the notice about data of an ended user`() =
        picture("LateSilence_two_notices") {
            DataLeftNotice(isLeft = true) {
                LateSilenceNotice(problem = NO_ANSWER, active = null, onClose = {}) { Content() }
            }
        }
}

@Composable
@NonRestartableComposable
private fun Content() = EmptyState(title = "Content", explanation = "The screen below the notice")
