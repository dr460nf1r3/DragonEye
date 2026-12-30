package org.dr460nf1r3.dragoneye.core.ui.button

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection

/** The main action of a group of buttons. A group has at most one. */
@Composable
public fun FirstButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    @DrawableRes icon: Int? = null,
) {
    RankButton(
        look = ButtonLook(ButtonDefaults.buttonColors()),
        text = text,
        onClick = onClick,
        modifier = modifier,
        isEnabled = isEnabled,
        mark = iconMark(icon),
    )
}

/**
 * The next action after a [FirstButton] or a [MainButton], and the start of a group without a main action. With
 * [hasMenu] it has an arrow, and with [isOneLine] a long text of a server is cut off.
 */
@Composable
public fun SecondButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    @DrawableRes icon: Int? = null,
    hasMenu: Boolean = false,
    isOneLine: Boolean = false,
) {
    RankButton(
        look = ButtonLook(ButtonDefaults.filledTonalButtonColors()),
        text = text,
        onClick = onClick,
        modifier = modifier,
        isEnabled = isEnabled,
        mark = iconMark(icon),
        hasMenu = hasMenu,
        isOneLine = isOneLine,
    )
}

/**
 * Each action of a group after the [SecondButton]. TalkBack reads the [iconDescription] if the icon says more than the
 * text. The [hasMenu] and the [isOneLine] are the ones of a [SecondButton].
 */
@Composable
public fun OtherButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    @DrawableRes icon: Int? = null,
    iconDescription: String? = null,
    hasMenu: Boolean = false,
    isOneLine: Boolean = false,
) {
    RankButton(
        look = ButtonLook(ButtonDefaults.outlinedButtonColors(), ButtonDefaults.outlinedButtonBorder(isEnabled)),
        text = text,
        onClick = onClick,
        modifier = modifier,
        isEnabled = isEnabled,
        mark = iconMark(icon, iconDescription),
        hasMenu = hasMenu,
        isOneLine = isOneLine,
    )
}

/** Each action after the [FirstButton] on an area in the colour of a severity, for example in a notice. */
@Composable
public fun NoticeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    RankButton(
        look = noticeLook(isEnabled),
        text = text,
        onClick = onClick,
        modifier = modifier,
        isEnabled = isEnabled,
    )
}

@Composable
internal fun RankButton(
    look: ButtonLook,
    text: String,
    onClick: () -> Unit,
    isEnabled: Boolean,
    modifier: Modifier = Modifier,
    mark: ButtonMark? = null,
    rest: String? = null,
    hasMenu: Boolean = false,
    isOneLine: Boolean = false,
) {
    LookButton(
        look = look,
        onClick = onClick,
        isEnabled = isEnabled,
        contentPadding = rankPadding(hasStartIcon = mark != null, hasEndIcon = hasMenu),
        modifier = modifier,
    ) {
        ButtonContent(
            text = text,
            mark = mark,
            rest = rest,
            hasMenu = hasMenu,
            maxLines = if (isOneLine) 1 else Int.MAX_VALUE,
        )
    }
}

// An icon has less space than a text to the round end of the button. Material only has a constant for the start.
@Composable
@ReadOnlyComposable
private fun rankPadding(
    hasStartIcon: Boolean,
    hasEndIcon: Boolean,
): PaddingValues {
    val direction = LocalLayoutDirection.current
    val besideText = ButtonDefaults.ContentPadding
    val besideIcon = ButtonDefaults.ButtonWithIconContentPadding.calculateStartPadding(direction)
    return PaddingValues(
        start = if (hasStartIcon) besideIcon else besideText.calculateStartPadding(direction),
        top = besideText.calculateTopPadding(),
        end = if (hasEndIcon) besideIcon else besideText.calculateEndPadding(direction),
        bottom = besideText.calculateBottomPadding(),
    )
}
