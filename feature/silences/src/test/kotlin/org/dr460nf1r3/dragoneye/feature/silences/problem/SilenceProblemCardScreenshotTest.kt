package org.dr460nf1r3.dragoneye.feature.silences.problem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.silences.PROFILE
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblem.Reason
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblem.Write
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val NO_NETWORK = Reason.Failed(StackError.NoNetwork(NetworkState.NONE))
private val PROBLEMS =
    listOf(
        Write.SAVE to Reason.Unconfirmed(alerts = 12),
        Write.EXTEND to NO_NETWORK,
        Write.END to Reason.Failed(StackError.AnswerLost),
        Write.UNDO to NO_NETWORK,
    )

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SilenceProblemCardScreenshotTest {
    @Test
    @Config(qualifiers = "w400dp-h900dp-notnight-xhdpi")
    fun light() = capture("Problem_light")

    @Test
    @Config(qualifiers = "de-w400dp-h1000dp-night-xhdpi")
    fun `another profile in German`() = capture("Problem_other_profile_german_dark", isOtherProfile = true)

    @Test
    @Config(qualifiers = "w400dp-h1700dp-notnight-xhdpi", fontScale = 2f)
    fun `large font`() = capture("Problem_large_font", isOtherProfile = true)

    private fun capture(
        name: String,
        isOtherProfile: Boolean = false,
    ) = picture(name) {
        Surface {
            Column(
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.cardGap),
                modifier = Modifier.padding(MaterialTheme.spacing.screenMargin),
            ) {
                PROBLEMS.forEach { (write, reason) ->
                    SilenceProblemCard(
                        problem = SilenceProblem(profile = PROFILE, owner = "dragon", write = write, reason = reason),
                        isOtherProfile = isOtherProfile,
                        onClose = {},
                    )
                }
            }
        }
    }
}
