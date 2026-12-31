package org.dr460nf1r3.dragoneye.core.ui.button

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

private val MainButtonHeight = ButtonDefaults.MediumContainerHeight

/** The size of a [MainButton], also for a [SecondButton] below it and for what is in its place while the app works. */
public fun Modifier.mainButtonSize(): Modifier = fillMaxWidth().heightIn(min = MainButtonHeight)

/** The main action of a form, a sheet or a page of the setup, over the full width. */
@Composable
public fun MainButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    @DrawableRes icon: Int? = null,
) {
    LookButton(
        look = ButtonLook(ButtonDefaults.buttonColors()),
        onClick = onClick,
        isEnabled = isEnabled,
        contentPadding = ButtonDefaults.contentPaddingFor(MainButtonHeight),
        modifier = modifier.mainButtonSize(),
    ) {
        ButtonContent(text, iconMark(icon), style = MaterialTheme.typography.titleMediumEmphasized)
    }
}
