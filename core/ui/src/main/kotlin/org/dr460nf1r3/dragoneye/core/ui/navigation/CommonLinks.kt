package org.dr460nf1r3.dragoneye.core.ui.navigation

/** The ways to screens of other modules that more than one feature has. */
public data class CommonLinks(
    val onOpenSettings: () -> Unit = {},
    /** Signs in to the active profile. */
    val onSignIn: () -> Unit = {},
    val onOpenStackHealth: () -> Unit = {},
)
