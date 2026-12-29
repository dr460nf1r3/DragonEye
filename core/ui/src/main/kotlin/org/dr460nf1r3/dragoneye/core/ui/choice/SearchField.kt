package org.dr460nf1r3.dragoneye.core.ui.choice

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.R

/** The size of its icons also sets their distance to the edge, so a sheet with visible sizes does not change it. */
@Composable
public fun SearchField(
    text: TextFieldState,
    placeholder: String,
    modifier: Modifier = Modifier,
    isFocused: Boolean = false,
) {
    val focus = remember { FocusRequester() }
    if (isFocused) SideEffect(Unit) { focus.requestFocus() }
    val container = MaterialTheme.colorScheme.surfaceContainerHigh
    val target = LocalViewConfiguration.current.minimumTouchTargetSize.width
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides target) {
        TextField(
            state = text,
            placeholder = { Text(placeholder) },
            leadingIcon = { Icon(painterResource(R.drawable.ui_search), contentDescription = null) },
            trailingIcon =
                if (text.text.isEmpty()) {
                    null
                } else {
                    { ClearButton(onClick = text::clearText) }
                },
            lineLimits = TextFieldLineLimits.SingleLine,
            shape = CircleShape,
            colors =
                TextFieldDefaults.colors(
                    focusedContainerColor = container,
                    unfocusedContainerColor = container,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
            modifier = modifier.fillMaxWidth().focusRequester(focus),
        )
    }
}

@Composable
private fun ClearButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.ui_clear),
            contentDescription = stringResource(R.string.ui_clear_search),
        )
    }
}
