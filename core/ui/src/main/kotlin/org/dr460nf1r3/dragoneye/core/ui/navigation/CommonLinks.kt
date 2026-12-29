package org.dr460nf1r3.dragoneye.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu

/** The ways to screens of other modules that more than one feature has. */
public data class CommonLinks(
    val onOpenSettings: () -> Unit = {},
    /** Signs in to the active profile. */
    val onSignIn: () -> Unit = {},
    val onOpenStackHealth: () -> Unit = {},
)

/** The last group in the menu of a top-level destination. */
@Composable
@ReadOnlyComposable
public fun CommonLinks.menuEntries(): List<Menu.Entry> =
    listOf(
        Menu.Entry(stringResource(R.string.ui_stack_health), onClick = onOpenStackHealth, icon = R.drawable.ui_health),
        Menu.Entry(stringResource(R.string.ui_settings), onClick = onOpenSettings, icon = R.drawable.ui_settings),
    )
