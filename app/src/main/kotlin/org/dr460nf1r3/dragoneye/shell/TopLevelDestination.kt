package org.dr460nf1r3.dragoneye.shell

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey

internal data class TopLevelDestination(
    val key: NavKey,
    @get:StringRes val label: Int,
    @get:DrawableRes val icon: Int,
)
