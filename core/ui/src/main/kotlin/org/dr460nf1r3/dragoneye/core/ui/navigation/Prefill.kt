package org.dr460nf1r3.dragoneye.core.ui.navigation

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.FormOrigin

/**
 * What a form starts with if another screen has the [values] for it. The key of a screen can have it, because the text
 * that the user types in a form is in the saved state too.
 */
@Serializable
public data class Prefill<T>(
    val values: T,
    val origin: FormOrigin,
)
