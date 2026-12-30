package org.dr460nf1r3.dragoneye.core.ui.input

import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.painterResource

/** The icon button at the end of a field. TalkBack reads the [description]. */
@Immutable
public data class InputAction(
    @param:DrawableRes val icon: Int,
    val description: String,
    val isEnabled: Boolean = true,
    val onClick: () -> Unit,
)

@Composable
internal fun ActionButton(action: InputAction) {
    IconButton(onClick = action.onClick, enabled = action.isEnabled) {
        Icon(painterResource(action.icon), contentDescription = action.description)
    }
}
