package org.dr460nf1r3.dragoneye.feature.query.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.ui.navigation.QueryScreenKey

/** The history and the saved queries of the active profile. */
@Serializable
data object QueryLogKey : QueryScreenKey {
    override val empty: NavKey get() = this
}
