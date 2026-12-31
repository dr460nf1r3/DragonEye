package org.dr460nf1r3.dragoneye.shell

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblem
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblemCard

/** Shows the [problem] of a write above the screens in [content], because the screen of the write is closed. */
@Composable
internal fun LateSilenceNotice(
    problem: SilenceProblem?,
    active: ProfileId?,
    onClose: (SilenceProblem) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) = BelowNotice(
    notice =
        problem?.let { late ->
            { place ->
                SilenceProblemCard(
                    problem = late,
                    isOtherProfile = late.profile.id != active,
                    onClose = { onClose(late) },
                    modifier = place,
                )
            }
        },
    modifier = modifier,
    content = content,
)
