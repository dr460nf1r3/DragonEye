package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator

@Composable
@ReadOnlyComposable
internal fun Operator.words(): String =
    stringResource(
        when (this) {
            Operator.EQUAL -> R.string.variableview_operator_equal
            Operator.NOT_EQUAL -> R.string.variableview_operator_not_equal
            Operator.MATCHES -> R.string.variableview_operator_matches
            Operator.NOT_MATCHES -> R.string.variableview_operator_not_matches
            Operator.LESS -> R.string.variableview_operator_less
            Operator.LESS_OR_EQUAL -> R.string.variableview_operator_less_or_equal
            Operator.GREATER -> R.string.variableview_operator_greater
            Operator.GREATER_OR_EQUAL -> R.string.variableview_operator_greater_or_equal
            Operator.ONE_OF -> R.string.variableview_operator_one_of
            Operator.NONE_OF -> R.string.variableview_operator_none_of
        },
    )
