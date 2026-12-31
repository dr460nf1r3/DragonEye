package org.dr460nf1r3.dragoneye.core.assistant.connection

import kotlinx.serialization.Serializable

/** The secret of the user for a model server. Its text form hides it, so no log and no error message can have it. */
@JvmInline
@Serializable
public value class ApiKey(
    public val value: String,
) {
    override fun toString(): String = "ApiKey(hidden)"
}
