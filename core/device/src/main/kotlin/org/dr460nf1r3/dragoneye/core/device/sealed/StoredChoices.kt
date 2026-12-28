package org.dr460nf1r3.dragoneye.core.device.sealed

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.ChoiceStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.model.ProfileId

@Serializable
internal data class StoredChoices(
    val profiles: Map<ProfileId, OfUser> = emptyMap(),
) {
    /** What one [user] chose. The [dashboards] are in the order in which the user changed them. */
    @Serializable
    data class OfUser(
        val user: String,
        val dashboards: Map<String, VariableSelection> = emptyMap(),
    )
}

internal fun StoredChoices.OfUser.with(
    uid: String,
    selection: VariableSelection,
): StoredChoices.OfUser {
    val changed = dashboards - uid + (uid to selection)
    val tooMany = changed.keys.take((changed.size - ChoiceStore.LIMIT).coerceAtLeast(0))
    return copy(dashboards = changed - tooMany.toSet())
}
