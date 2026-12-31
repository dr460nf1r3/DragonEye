package org.dr460nf1r3.dragoneye.core.ui.button

import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource

/** An icon that is on or off. The [icon] is the one of the current state. */
@Composable
public fun ToggleIconButton(
    @DrawableRes icon: Int,
    description: String,
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    IconToggleButton(
        checked = isOn,
        onCheckedChange = toggling(onChange),
        shapes = IconButtonDefaults.toggleableShapes(),
        modifier = modifier,
    ) {
        Icon(painterResource(icon), description)
    }
}

/** The [onChange] with a haptic feedback that says the new state. */
@Composable
@ReadOnlyComposable
internal fun toggling(onChange: (Boolean) -> Unit): (Boolean) -> Unit {
    val haptics = LocalHapticFeedback.current
    return { isOn ->
        haptics.performHapticFeedback(if (isOn) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
        onChange(isOn)
    }
}
