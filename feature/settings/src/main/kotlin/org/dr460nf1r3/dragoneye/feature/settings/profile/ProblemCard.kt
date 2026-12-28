package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.feature.settings.R

/** Says that the phone still has the old profile. The user can repeat a choice at its own place. */
@Composable
internal fun ProblemCard(
    problem: ProfileProblem,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (problem) {
        ProfileProblem.NOT_SAVED -> {
            ErrorCard(error = StackError.StorageFailed, onRetry = null, onSignIn = {}, modifier = modifier)
        }

        ProfileProblem.NOT_DELETED -> {
            ErrorCard(
                error = StackError.StorageFailed,
                onRetry = onDelete,
                onSignIn = {},
                modifier = modifier,
                title = stringResource(R.string.settings_not_deleted),
                explanation = stringResource(R.string.settings_not_deleted_hint),
            )
        }
    }
}
