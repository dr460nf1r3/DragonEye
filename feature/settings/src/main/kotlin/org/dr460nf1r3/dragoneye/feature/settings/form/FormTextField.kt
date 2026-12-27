package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import org.dr460nf1r3.dragoneye.feature.settings.R

internal val ADDRESS =
    KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next)
internal val IDENTIFIER =
    KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next)
internal val NUMBER = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)

@Composable
internal fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes label: Int,
    @StringRes hint: Int?,
    problem: FormProblem?,
    keyboard: KeyboardOptions,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(label)) },
        supportingText = (problem?.message ?: hint)?.let { { Text(stringResource(it)) } },
        isError = problem != null,
        singleLine = true,
        keyboardOptions = keyboard,
        modifier = modifier.fillMaxWidth(),
    )
}

@get:StringRes
internal val FormProblem.message: Int
    get() =
        when (this) {
            FormProblem.MISSING -> R.string.settings_problem_missing
            FormProblem.NOT_HTTPS -> R.string.settings_problem_https
            FormProblem.NOT_AN_ADDRESS -> R.string.settings_problem_address
            FormProblem.NO_OPENID -> R.string.settings_problem_openid
            FormProblem.NO_NAME -> R.string.settings_problem_no_name
            FormProblem.SAME_NAME -> R.string.settings_problem_same_name
            FormProblem.SAME_SERVER -> R.string.settings_problem_same_server
            FormProblem.NOT_MINUTES -> R.string.settings_problem_minutes
            FormProblem.NOT_A_LIMIT -> R.string.settings_problem_limit
            FormProblem.LOCKED -> R.string.settings_problem_locked
        }
