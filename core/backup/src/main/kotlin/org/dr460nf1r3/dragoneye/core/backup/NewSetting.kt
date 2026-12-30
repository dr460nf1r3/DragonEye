package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.serialization.json.JsonElement
import org.dr460nf1r3.dragoneye.core.model.Outcome

/** The value of a file for one setting of the phone. */
internal data class NewSetting(
    val isValid: Boolean,
    val write: suspend () -> Outcome<Unit>,
)

/** Null if the [content] is not what the part expects. */
internal fun <T : Any> SettingPart<T>.decoded(content: JsonElement): NewSetting? =
    CONTENT_JSON.read(format, content)?.let { value -> NewSetting(isValid(value)) { replace(value) } }
