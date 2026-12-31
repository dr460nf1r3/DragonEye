package org.dr460nf1r3.dragoneye.core.queryview

import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** Asks for a name and saves the query. A name that is already in use [isKnown]. */
@Composable
internal fun SaveButton(
    isEnabled: Boolean,
    isKnown: (name: String) -> Boolean,
    onSave: (name: String) -> Unit,
) {
    var isNaming by rememberSaveable { mutableStateOf(false) }
    BarButton(
        icon = Icons.drawable.ui_save,
        description = stringResource(R.string.queryview_save),
        onClick = { isNaming = true },
        isEnabled = isEnabled,
    )
    if (isNaming) {
        SaveDialog(
            isKnown = isKnown,
            onSave = { name ->
                isNaming = false
                onSave(name)
            },
            onDismiss = { isNaming = false },
        )
    }
}

/** An action of the top bar. */
@Composable
internal fun BarButton(
    @DrawableRes icon: Int,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    IconButton(onClick = onClick, modifier = modifier, enabled = isEnabled) {
        Icon(painterResource(icon), description)
    }
}
