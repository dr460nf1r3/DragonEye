package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.model.ProfileId

@Serializable
internal data class StoredTemplates(
    /** The templates of each profile with the digest of their user. */
    val users: Map<ProfileId, Map<String, List<SilenceTemplate>>> = emptyMap(),
)

internal fun StoredTemplates.templatesOf(
    profile: ProfileId,
    user: String,
): List<SilenceTemplate> = users[profile]?.get(user).orEmpty()

internal fun StoredTemplates.with(
    profile: ProfileId,
    user: String,
    templates: List<SilenceTemplate>,
): StoredTemplates = StoredTemplates(users + (profile to users[profile].orEmpty() + (user to templates)))
