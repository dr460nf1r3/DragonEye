package org.dr460nf1r3.dragoneye.feature.assistant.entry

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.feature.assistant.ModelName

/** The assistant of a [profile] in the overview of the settings. The [model] is null while it is off. */
@Immutable
internal data class AssistantEntry(
    val profile: String,
    val model: ModelName?,
)
