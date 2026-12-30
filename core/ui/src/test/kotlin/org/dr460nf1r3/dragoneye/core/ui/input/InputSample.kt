package org.dr460nf1r3.dragoneye.core.ui.input

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.choice.SearchField
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

internal const val PROBLEM = "Write a label as name=\"value\""
private const val LINES = "The disk of the database is full.\nThe service stops for one hour."
private val Add = InputAction(R.drawable.ui_add, "Add", onClick = {})

/** The fields of a form in each state. The one in the [focusedModifier] has the focus. */
@Composable
internal fun FormSample(
    modifier: Modifier = Modifier,
    focusedModifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap)) {
        InputField(
            state = TextFieldState(),
            label = "Empty",
            hint = "What the field is for",
            action = Add,
        )
        InputField(value = "prometheus.example.com", onValueChange = {}, label = "Filled")
        InputField(
            state = TextFieldState("node"),
            label = "Focused",
            modifier = focusedModifier,
            action = Add,
        )
        InputField(
            state = TextFieldState("severity="),
            label = "Label filter",
            problem = PROBLEM,
            action = Add,
        )
        InputField(TextFieldState("admin"), "Disabled", isEnabled = false)
        SecretInputField(
            state = TextFieldState("secret"),
            label = "Password",
            isVisible = false,
            action = Add,
        )
        InputField(TextFieldState(LINES), "Comment", lineLimits = TextFieldLineLimits.Default)
    }
}

/** The one in the [focusedModifier] has the focus. */
@Composable
internal fun SearchSample(
    modifier: Modifier = Modifier,
    focusedModifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap)) {
        SearchField(TextFieldState(), placeholder = "Search dashboards")
        SearchField(TextFieldState("postg"), placeholder = "Search dashboards", modifier = focusedModifier)
    }
}
