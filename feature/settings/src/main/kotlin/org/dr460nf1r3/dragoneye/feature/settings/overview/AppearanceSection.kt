package org.dr460nf1r3.dragoneye.feature.settings.overview

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.model.Appearance
import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.dr460nf1r3.dragoneye.core.model.ThemeMode
import org.dr460nf1r3.dragoneye.core.ui.choice.rowColors
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.navigation.openLanguageSettings
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.settings.R

@Composable
internal fun AppearanceChoices(
    appearance: Appearance,
    onChange: (Appearance) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap), modifier = modifier) {
        ConnectedChoice(
            options = ThemeMode.entries,
            chosen = appearance.mode,
            onChoose = { onChange(appearance.copy(mode = it)) },
            isFilled = true,
        ) { stringResource(it.label) }
        ConnectedChoice(
            options = ThemeColors.entries,
            chosen = appearance.colors,
            onChoose = { onChange(appearance.copy(colors = it)) },
            isFilled = true,
        ) { stringResource(it.label) }
    }
}

/** Android has the list of the languages, so the choice is the same as in the system settings. */
@Composable
internal fun LanguageRow(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    SegmentedListItem(
        onClick = context::openLanguageSettings,
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = rowColors(),
        leadingContent = { Icon(painterResource(R.drawable.settings_language), contentDescription = null) },
        supportingContent = { Text(stringResource(R.string.settings_this_language)) },
        modifier = modifier,
    ) {
        Text(stringResource(R.string.settings_language))
    }
}

@get:StringRes
private val ThemeMode.label: Int
    get() =
        when (this) {
            ThemeMode.SYSTEM -> R.string.settings_theme_system
            ThemeMode.LIGHT -> R.string.settings_theme_light
            ThemeMode.DARK -> R.string.settings_theme_dark
        }

@get:StringRes
private val ThemeColors.label: Int
    get() =
        when (this) {
            ThemeColors.WALLPAPER -> R.string.settings_colors_wallpaper
            ThemeColors.BRAND -> R.string.settings_colors_brand
        }
