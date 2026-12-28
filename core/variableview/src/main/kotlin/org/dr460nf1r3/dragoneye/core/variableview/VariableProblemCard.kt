package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableProblem
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

/** Says why the options of a variable are missing. It keeps its value, so the panels can still have data. */
@Composable
internal fun VariableProblemCard(
    problem: VariableProblem,
    onRetry: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (problem) {
        is VariableProblem.Failed -> {
            ErrorCard(error = problem.error, onRetry = onRetry, onSignIn = onSignIn, modifier = modifier)
        }

        is VariableProblem.OtherSource -> {
            NoticeCard(
                severity = Severity.WARNING,
                title = stringResource(R.string.variableview_values_missing),
                explanation = stringResource(R.string.variableview_other_source, problem.type),
                modifier = modifier,
            )
        }
    }
}
