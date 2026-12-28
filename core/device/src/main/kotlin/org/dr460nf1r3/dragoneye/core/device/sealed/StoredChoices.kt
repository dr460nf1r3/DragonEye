package org.dr460nf1r3.dragoneye.core.device.sealed

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.ChoiceStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** The dashboards of a profile are in the order in which the user changed them. */
@Serializable
internal data class StoredChoices(
    val profiles: Map<ProfileId, Map<String, VariableSelection>> = emptyMap(),
)

internal fun StoredChoices.with(
    profile: ProfileId,
    uid: String,
    selection: VariableSelection,
): StoredChoices {
    val dashboards = profiles[profile].orEmpty() - uid + (uid to selection)
    val tooMany = dashboards.keys.take((dashboards.size - ChoiceStore.LIMIT).coerceAtLeast(0))
    return StoredChoices(profiles + (profile to dashboards - tooMany.toSet()))
}

internal fun StoredChoices.without(
    profile: ProfileId,
    uid: String,
): StoredChoices = StoredChoices(profiles + (profile to profiles[profile].orEmpty() - uid))
