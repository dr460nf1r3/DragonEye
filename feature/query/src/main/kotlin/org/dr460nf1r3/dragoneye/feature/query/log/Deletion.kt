package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** A query that the user deleted and can take back. */
@Immutable
internal data class Deletion(
    val profile: ProfileId,
    val query: LoggedQuery,
)
