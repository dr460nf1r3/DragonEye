package org.dr460nf1r3.dragoneye.core.ui.button

import androidx.annotation.DrawableRes
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.Hyphens

/** Each shared button without a visible container. */
@Composable
internal fun PlainTextButton(
    text: String,
    @DrawableRes icon: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    hyphens: Hyphens = Hyphens.Unspecified,
) {
    LookButton(
        look = ButtonLook(ButtonDefaults.textButtonColors()),
        onClick = onClick,
        isEnabled = isEnabled,
        contentPadding = ButtonDefaults.TextButtonContentPadding,
        modifier = modifier,
    ) {
        val style = LocalTextStyle.current.copy(hyphens = hyphens)
        ButtonContent(text = text, mark = iconMark(icon), maxLines = maxLines, style = style)
    }
}
