package org.dr460nf1r3.dragoneye.feature.assistant

import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.model.Profile

/**
 * The prompt as the app has it. The user can replace the [default]. The [rules] are the part that the app always adds,
 * and they depend on the services of the profile and on the access.
 */
data class PromptTexts(
    val default: String,
    val rules: (Profile, Access) -> String,
)
