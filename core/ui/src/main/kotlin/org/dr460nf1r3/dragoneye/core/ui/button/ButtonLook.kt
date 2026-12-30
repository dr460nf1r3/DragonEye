package org.dr460nf1r3.dragoneye.core.ui.button

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** The colours and the outline of a button. All shared buttons only differ in this and in their height. */
@Immutable
internal data class ButtonLook(
    val colors: ButtonColors,
    val border: BorderStroke? = null,
)

/** The colour of the text around the button, because the one of an outlined button only fits a surface. */
@Composable
internal fun noticeLook(isEnabled: Boolean): ButtonLook {
    val color = LocalContentColor.current
    return ButtonLook(
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        border = ButtonDefaults.outlinedButtonBorder(isEnabled).copy(brush = SolidColor(color)),
    )
}

/** Each shared button of one part. The [content] is a [ButtonContent]. */
@Composable
internal fun LookButton(
    look: ButtonLook,
    onClick: () -> Unit,
    isEnabled: Boolean,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = isEnabled,
        colors = look.colors,
        elevation = null,
        border = look.border,
        contentPadding = contentPadding,
        modifier = modifier,
        content = content,
    )
}

/**
 * Places the icon, the text and the arrow of a menu for all buttons. A text that is cut off loses its end, and the
 * [rest] and the arrow stay.
 */
@Composable
internal fun RowScope.ButtonContent(
    text: String,
    mark: ButtonMark? = null,
    rest: String? = null,
    hasMenu: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    style: TextStyle = LocalTextStyle.current,
) {
    val gap = Modifier.width(MaterialTheme.spacing.iconGap)
    if (mark != null) {
        mark.Content()
        Spacer(gap)
    }
    Text(
        text = text,
        style = style,
        textAlign = if (mark == null) TextAlign.Center else TextAlign.Start,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false),
    )
    rest?.let { Text(it, maxLines = 1, softWrap = false) }
    if (hasMenu) {
        Spacer(gap)
        ButtonIcon(R.drawable.ui_expand)
    }
}

/** The mark of a [ButtonContent] that is a drawable, or null without an [icon]. */
internal fun iconMark(
    @DrawableRes icon: Int?,
    description: String? = null,
): ButtonMark? = icon?.let { ButtonMark { ButtonIcon(it, description) } }

@Composable
internal fun ButtonIcon(
    @DrawableRes icon: Int,
    description: String? = null,
) {
    Icon(painterResource(icon), description, Modifier.size(ButtonDefaults.SmallIconSize))
}
