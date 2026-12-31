package org.dr460nf1r3.dragoneye.feature.silences.component

import androidx.annotation.StringRes
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import org.dr460nf1r3.dragoneye.core.ui.input.InputField

/** A field for words and not for a value of the server. */
@Composable
internal fun TextInput(
    text: String,
    @StringRes label: Int,
    @StringRes hint: Int?,
    @StringRes problem: Int?,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
) {
    InputField(
        value = text,
        onValueChange = onChange,
        label = stringResource(label),
        modifier = modifier,
        hint = hint?.let { stringResource(it) },
        problem = problem?.let { stringResource(it) },
        lineLimits = lineLimits,
        keyboardOptions =
            KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
    )
}
