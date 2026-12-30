package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.serialization.json.JsonElement
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** The content of a file for one store of a profile. */
internal class NewData<T : Any>(
    private val part: ProfilePart<T>,
    private val content: T,
) {
    val isLogin: Boolean get() = part.isLogin

    fun isValidFor(profile: Profile): Boolean = part.isValid(profile, content)

    suspend fun writeFor(profile: Profile): Outcome<Unit> = part.add(profile, content)
}

/** Null if the [content] is not what the part expects. */
internal fun <T : Any> ProfilePart<T>.decoded(content: JsonElement): NewData<T>? =
    CONTENT_JSON.read(format, content)?.let { NewData(this, it) }
