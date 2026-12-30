package org.dr460nf1r3.dragoneye.feature.logs.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import org.dr460nf1r3.dragoneye.core.logs.logql.LineFilter
import org.dr460nf1r3.dragoneye.core.ui.input.InputAction
import org.dr460nf1r3.dragoneye.core.ui.input.InputField
import org.dr460nf1r3.dragoneye.core.ui.layout.VisibleSizes
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.logs.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

internal val literalKeyboard =
    KeyboardOptions(
        capitalization = KeyboardCapitalization.None,
        autoCorrectEnabled = false,
        imeAction = ImeAction.Done,
    )

/** Adds a text, or a regular expression, that each line must have. The choice comes with the first character. */
@Composable
internal fun LineFilterField(
    onAdd: (LineFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val text = rememberTextFieldState()
    var isRegex by rememberSaveable { mutableStateOf(false) }
    val operation = if (isRegex) LineFilter.Operation.MATCHES else LineFilter.Operation.CONTAINS
    val filter = LineFilter(text.text.toString(), operation)
    val isReady = filter.text.isNotEmpty() && filter.isValid
    val add = {
        onAdd(filter)
        text.clearText()
    }
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap), modifier = modifier) {
        InputField(
            state = text,
            label = stringResource(if (isRegex) R.string.logs_line_matches else R.string.logs_line_contains),
            problem = if (filter.isValid) null else stringResource(R.string.logs_wrong_regex),
            action =
                InputAction(
                    icon = Icons.drawable.ui_add,
                    description = stringResource(R.string.logs_add_line_filter),
                    isEnabled = isReady,
                    onClick = add,
                ),
            keyboardOptions = literalKeyboard,
            onKeyboardAction = { if (isReady) add() },
        )
        if (isRegex || text.text.isNotEmpty()) RegexChip(isRegex, onChange = { isRegex = it })
    }
}

@Composable
private fun RegexChip(
    isRegex: Boolean,
    onChange: (Boolean) -> Unit,
) {
    VisibleSizes {
        FilterChip(
            selected = isRegex,
            onClick = { onChange(!isRegex) },
            label = { Text(stringResource(R.string.logs_regex)) },
            leadingIcon =
                if (isRegex) {
                    {
                        Icon(
                            painter = painterResource(Icons.drawable.ui_done),
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize),
                        )
                    }
                } else {
                    null
                },
            shape = CircleShape,
        )
    }
}
